package com.awd.gateway;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.loadbalancer.core.RandomLoadBalancer;
import org.springframework.cloud.loadbalancer.core.ReactorServiceInstanceLoadBalancer;
import org.springframework.cloud.loadbalancer.core.RoundRobinLoadBalancer;
import org.springframework.cloud.loadbalancer.support.LoadBalancerClientFactory;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;
import reactor.netty.DisposableServer;
import reactor.netty.http.server.HttpServer;

import static org.assertj.core.api.Assertions.assertThat;

/** Dynamic routes, without Eureka: a small server plays Job and answers with the path it receives. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "eureka.client.enabled=false")
@Import(TestTokens.class)
class GatewayApplicationTests {

    private static final DisposableServer BACKEND = HttpServer.create().port(0)
            .handle((request, response) -> request.uri().endsWith("/created")
                    ? response.status(201).header("Location", "http://10.0.0.1:8082/api/jobs/7").send()
                    : response.sendString(Mono.just(request.uri())))
            .bindNow();

    @DynamicPropertySource
    static void services(DynamicPropertyRegistry registry) {
        registry.add("spring.cloud.discovery.client.simple.instances.job[0].uri",
                () -> "http://localhost:" + BACKEND.port());
    }

    @AfterAll
    static void stop() {
        BACKEND.disposeNow();
    }

    @Autowired
    private WebTestClient anonymous;

    /** Calls the gateway as an admin. */
    private WebTestClient client;

    @BeforeEach
    void signIn() {
        client = as("admin");
    }

    private WebTestClient as(String token) {
        return anonymous.mutate().defaultHeader("Authorization", "Bearer " + token).build();
    }

    private static void assertStatus(WebTestClient client, HttpMethod method, String path, int status) {
        client.method(method).uri(path).exchange().expectStatus().isEqualTo(status);
    }

    @Autowired
    private LoadBalancerClientFactory loadBalancers;

    private void assertForwarded(String publicPath, String servicePath) {
        client.get().uri(publicPath).exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo(servicePath);
    }

    @Test
    void publicPathsAreRewritten() {
        assertForwarded("/jobs", "/api/jobs");
        assertForwarded("/jobs/1", "/api/jobs/1");
        assertForwarded("/jobs?available=true", "/api/jobs?available=true");
    }

    @Test
    void apiPathsAreNotChanged() {
        assertForwarded("/api/jobs/1", "/api/jobs/1");
        assertForwarded("/api/categories/1/jobs", "/api/categories/1/jobs");
    }

    @Test
    void documentationIsForwarded() {
        assertForwarded("/jobs/v3/api-docs", "/v3/api-docs");
    }

    @Test
    void locationHeaderHidesTheMicroservice() {
        client.get().uri("/jobs/created").header("Host", "localhost:8085").exchange()
                .expectStatus().isCreated()
                .expectHeader().valueEquals("Location", "http://localhost:8085/api/jobs/7");
    }

    @Test
    void withoutValidTokenReturns401() {
        for (String path : new String[]{"/candidat/1", "/jobs/1", "/api/meetings/hello", "/unknown", "/actuator/metrics"}) {
            assertStatus(anonymous, HttpMethod.GET, path, 401);
            assertStatus(as("forged"), HttpMethod.GET, path, 401);
        }
    }

    @Test
    void userReadsAndAdminWrites() {
        assertStatus(as("user"), HttpMethod.GET, "/candidat/1", 200); // fallback, but the security let it pass
        assertStatus(as("user"), HttpMethod.GET, "/jobs/1", 200);
        for (String path : new String[]{"/candidat/1", "/api/candidates/1", "/api/addresses/1", "/jobs/1", "/api/categories/1"}) {
            assertStatus(as("user"), HttpMethod.DELETE, path, 403);
        }
        assertStatus(as("admin"), HttpMethod.DELETE, "/jobs/1", 200);
    }

    @Test
    void tokenWithoutRole() {
        assertStatus(as("service"), HttpMethod.GET, "/jobs/1", 200);
        assertStatus(as("service"), HttpMethod.GET, "/candidat/1", 403);
        assertStatus(as("service"), HttpMethod.POST, "/jobs", 403);
    }

    @Test
    void healthAndDocumentationStayOpen() {
        assertStatus(anonymous, HttpMethod.GET, "/actuator/info", 200);
        assertStatus(anonymous, HttpMethod.GET, "/jobs/v3/api-docs", 200);
    }

    @Test
    void unknownPathReturns404() {
        client.get().uri("/unknown").exchange().expectStatus().isNotFound();
    }

    @Test
    void fallbackAnswersWhenCandidatIsMissing() {
        client.get().uri("/candidat/1").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.degraded").isEqualTo(true);
        client.post().uri("/candidat").exchange().expectStatus().isEqualTo(503);
    }

    @Test
    void randomIsUsedForCandidatOnly() {
        assertThat(loadBalancer("candidat")).isInstanceOf(RandomLoadBalancer.class);
        assertThat(loadBalancer("job")).isInstanceOf(RoundRobinLoadBalancer.class);
    }

    private Object loadBalancer(String service) {
        return loadBalancers.getInstance(service, ReactorServiceInstanceLoadBalancer.class);
    }
}
