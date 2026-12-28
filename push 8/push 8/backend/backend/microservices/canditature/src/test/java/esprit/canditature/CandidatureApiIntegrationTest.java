package esprit.canditature;

import com.sun.net.httpserver.HttpServer;
import esprit.canditature.entity.Application;
import esprit.canditature.repository.ApplicationRepository;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Real Feign clients; a small HTTP server plays CANDIDAT and JOB. No Eureka, no MySQL. */
@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:candidature_test;MODE=MySQL",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class CandidatureApiIntegrationTest {

    private static final String URL = "/mic3/candidature/applications";
    private static final String CANDIDATE_1 = """
            {"id":1,"firstname":"Badia","lastname":"Abouhdid","email":"badia@example.com",
             "address":{"id":1,"street":"Avenue Habib Bourguiba","houseNumber":"12B","zipCode":"1001","candidateId":1}}""";

    /** path -> JSON. "500" simulates a broken service; an unknown path answers 404. */
    private static final Map<String, String> REMOTE = new ConcurrentHashMap<>();
    /** Authorization header of each call received by CANDIDAT and JOB. */
    private static final List<String> AUTHORIZATIONS = new CopyOnWriteArrayList<>();
    private static final HttpServer SERVER = startServer();

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ApplicationRepository repository;
    @Autowired
    private CircuitBreakerRegistry circuitBreakers;

    private static HttpServer startServer() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/", exchange -> {
                String json = REMOTE.getOrDefault(exchange.getRequestURI().getPath(), "404");
                AUTHORIZATIONS.add(String.valueOf(exchange.getRequestHeaders().getFirst("Authorization")));
                int status = json.matches("\\d{3}") ? Integer.parseInt(json) : 200;
                byte[] body = json.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void services(DynamicPropertyRegistry registry) {
        String uri = "http://localhost:" + SERVER.getAddress().getPort();
        registry.add("spring.cloud.discovery.client.simple.instances.CANDIDAT[0].uri", () -> uri);
        registry.add("spring.cloud.discovery.client.simple.instances.JOB[0].uri", () -> uri);
    }

    @AfterAll
    static void stop() {
        SERVER.stop(0);
    }

    @BeforeEach
    void reset() {
        repository.deleteAll();
        circuitBreakers.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
        REMOTE.clear();
        AUTHORIZATIONS.clear();
        REMOTE.put("/mic1/candidates/1", CANDIDATE_1);
        REMOTE.put("/api/jobs/1", job(1, true));
        REMOTE.put("/api/jobs/2", job(2, true));
        REMOTE.put("/api/jobs/4", job(4, false));
    }

    private static String job(long id, boolean available) {
        return "{\"id\":" + id + ",\"name\":\"Job " + id + "\",\"description\":\"d\",\"available\":" + available
                + ",\"date\":\"2026-09-01\",\"category\":{\"id\":1,\"name\":\"Data\",\"description\":\"d\"}}";
    }

    private ResultActions apply(long candidateId, long jobId) throws Exception {
        return send("{\"candidateId\":" + candidateId + ",\"jobId\":" + jobId + ",\"motivation\":\"Motivée\"}");
    }

    private ResultActions send(String json) throws Exception {
        return mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private long existing(long jobId) {
        return repository.save(new Application(1L, jobId, "Motivée", LocalDate.of(2026, 9, 2))).getId();
    }

    @Test
    void demonstrationReturnsTheCandidateWithItsAddress() throws Exception {
        mvc.perform(get("/mic3/candidature/candidat/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstname").value("Badia"))
                .andExpect(jsonPath("$.address.zipCode").value("1001"));
        mvc.perform(get("/mic3/candidature/candidat/99")).andExpect(status().isNotFound());
    }

    @Test
    void applyUsesTodayByDefault() throws Exception {
        apply(1, 1).andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.candidateId").value(1))
                .andExpect(jsonPath("$.applicationDate").value(LocalDate.now().toString()));
    }

    @Test
    void rules1And2UnknownCandidateOrJobReturns404() throws Exception {
        apply(99, 1).andExpect(status().isNotFound()).andExpect(jsonPath("$.detail").value("Candidat introuvable"));
        apply(1, 99).andExpect(status().isNotFound()).andExpect(jsonPath("$.detail").value("Job introuvable"));
        assertThat(repository.count()).isZero();
    }

    @Test
    void rule3ClosedJobReturns409() throws Exception {
        apply(1, 4).andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value("Ce job n'est plus disponible"));
    }

    @Test
    void rule4SecondApplicationReturns409() throws Exception {
        apply(1, 1).andExpect(status().isCreated());
        apply(1, 1).andExpect(status().isConflict());
        apply(1, 2).andExpect(status().isCreated());
        // the database refuses it too
        assertThatThrownBy(() -> existing(1)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rule5AndMissingFieldsReturn400() throws Exception {
        send("{\"candidateId\":1,\"jobId\":1,\"motivation\":\"x\",\"applicationDate\":\"" + LocalDate.now().plusDays(1) + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.applicationDate").exists());
        send("{\"motivation\":\" \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.candidateId").exists())
                .andExpect(jsonPath("$.errors.jobId").exists())
                .andExpect(jsonPath("$.errors.motivation").exists());
        send("not json").andExpect(status().isBadRequest());
    }

    @Test
    void listCanBeFiltered() throws Exception {
        existing(1);
        existing(2);
        mvc.perform(get(URL)).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get(URL + "?jobId=2")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get(URL + "?candidateId=1&jobId=1")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get(URL + "?candidateId=5")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void detailsContainTheCandidateAndTheJob() throws Exception {
        mvc.perform(get(URL + "/" + existing(1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.candidate.lastname").value("Abouhdid"))
                .andExpect(jsonPath("$.job.name").value("Job 1"))
                .andExpect(jsonPath("$.job.date").value("2026-09-01"));
        mvc.perform(get(URL + "/9999")).andExpect(status().isNotFound());
    }

    @Test
    void updateAndDelete() throws Exception {
        String one = URL + "/" + existing(1);
        mvc.perform(put(one).contentType(MediaType.APPLICATION_JSON).content("{\"motivation\":\"Nouvelle\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.motivation").value("Nouvelle"))
                .andExpect(jsonPath("$.applicationDate").value("2026-09-02"));
        mvc.perform(put(one).contentType(MediaType.APPLICATION_JSON).content("{\"motivation\":\"  \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(delete(one)).andExpect(status().isNoContent());
        mvc.perform(delete(one)).andExpect(status().isNotFound());
    }

    @Test
    void brokenCandidatReturns503ThenTheCircuitOpens() throws Exception {
        REMOTE.put("/mic1/candidates/1", "500");
        for (int i = 0; i < 5; i++) {
            apply(1, 1).andExpect(status().isServiceUnavailable());
        }
        assertThat(circuitBreakers.circuitBreaker("CandidatClientfindByIdLong").getState())
                .isEqualTo(CircuitBreaker.State.OPEN);
        apply(1, 1).andExpect(status().isServiceUnavailable());
    }

    @Test
    void unknownIdsDoNotOpenTheCircuit() throws Exception {
        for (int i = 0; i < 10; i++) {
            apply(99, 1).andExpect(status().isNotFound());
            apply(1, 99).andExpect(status().isNotFound());
        }
        apply(1, 1).andExpect(status().isCreated());
    }

    @Test
    void brokenJobUsesTheFallbackForReadingOnly() throws Exception {
        long id = existing(1);
        REMOTE.put("/api/jobs/1", "500");
        mvc.perform(get(URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.candidate.firstname").value("Badia"))
                .andExpect(jsonPath("$.job.name").value("Offre momentanément indisponible"))
                .andExpect(jsonPath("$.job.available").isEmpty());
        apply(1, 1).andExpect(status().isServiceUnavailable());
    }

    @Test
    void theTokenOfTheUserIsRelayed() throws Exception {
        mvc.perform(post(URL).header("Authorization", "Bearer abc").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"candidateId\":1,\"jobId\":1,\"motivation\":\"x\"}"))
                .andExpect(status().isCreated());
        assertThat(AUTHORIZATIONS).containsExactly("Bearer abc", "Bearer abc");
    }

    @Test
    void refusedTokenDoesNotOpenTheCircuit() throws Exception {
        for (String status : List.of("401", "403")) {
            REMOTE.put("/mic1/candidates/1", status);
            for (int i = 0; i < 6; i++) {
                apply(1, 1).andExpect(status().is(Integer.parseInt(status)));
            }
        }
        assertThat(circuitBreakers.circuitBreaker("CandidatClientfindByIdLong").getState())
                .isEqualTo(CircuitBreaker.State.CLOSED);
    }

    @Test
    void unreadableAnswerReturns502() throws Exception {
        REMOTE.put("/mic1/candidates/1", "{\"id\":\"abc\"}");
        apply(1, 1).andExpect(status().isBadGateway());
        REMOTE.put("/mic1/candidates/1", CANDIDATE_1);
        REMOTE.put("/api/jobs/1", "{\"id\":\"abc\"}");
        apply(1, 1).andExpect(status().isBadGateway());
    }
}
