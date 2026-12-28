package com.awd.candidat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 401 without a valid token, 403 with the wrong role. Keycloak is not needed: only the token decoder is replaced. */
@SpringBootTest(properties = {"eureka.client.enabled=false", "spring.sql.init.mode=never",
        "spring.rabbitmq.listener.simple.auto-startup=false"})
@AutoConfigureMockMvc
class CandidatSecurityTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private JwtDecoder decoder;

    @BeforeEach
    void tokens() {
        when(decoder.decode(anyString())).thenThrow(new BadJwtException("invalid"));
        token("ahmed", Map.of("candidat-service", Map.of("roles", List.of("admin"))));
        token("amine", Map.of("candidat-service", Map.of("roles", List.of("user"))));
        token("other-client", Map.of("another-application", Map.of("roles", List.of("admin"))));
        doReturn(jwt("no-role").build()).when(decoder).decode("no-role");
    }

    private static Jwt.Builder jwt(String name) {
        return Jwt.withTokenValue(name).header("alg", "RS256").subject(name);
    }

    private void token(String name, Map<String, Object> resourceAccess) {
        doReturn(jwt(name).claim("resource_access", resourceAccess).build()).when(decoder).decode(name);
    }

    private ResultActions call(HttpMethod method, String url, String token) throws Exception {
        var request = request(method, url).contentType(MediaType.APPLICATION_JSON)
                .content("{\"firstname\":\"A\",\"lastname\":\"B\",\"email\":\"a" + System.nanoTime() + "@example.com\"}");
        return mvc.perform(token == null ? request : request.header("Authorization", "Bearer " + token));
    }

    @Test
    void withoutValidTokenReturns401() throws Exception {
        for (String url : List.of("/api/candidates", "/mic1/candidates", "/api/addresses", "/h2")) {
            call(HttpMethod.GET, url, null).andExpect(status().isUnauthorized());
            call(HttpMethod.GET, url, "forged").andExpect(status().isUnauthorized());
        }
    }

    @Test
    void userCanOnlyRead() throws Exception {
        call(HttpMethod.GET, "/api/candidates", "amine").andExpect(status().isOk());
        call(HttpMethod.GET, "/api/addresses", "amine").andExpect(status().isOk());
        call(HttpMethod.POST, "/api/candidates", "amine").andExpect(status().isForbidden());
        call(HttpMethod.PUT, "/api/candidates/1", "amine").andExpect(status().isForbidden());
        call(HttpMethod.DELETE, "/mic1/candidates/1", "amine").andExpect(status().isForbidden());
        call(HttpMethod.DELETE, "/api/addresses/1", "amine").andExpect(status().isForbidden());
    }

    @Test
    void adminCanWrite() throws Exception {
        call(HttpMethod.GET, "/api/candidates", "ahmed").andExpect(status().isOk());
        call(HttpMethod.POST, "/api/candidates", "ahmed").andExpect(status().isCreated());
        call(HttpMethod.DELETE, "/api/candidates/999", "ahmed").andExpect(status().isNotFound());
    }

    @Test
    void rolesOfAnotherClientAreIgnored() throws Exception {
        call(HttpMethod.GET, "/api/candidates", "no-role").andExpect(status().isForbidden());
        call(HttpMethod.GET, "/api/candidates", "other-client").andExpect(status().isForbidden());
    }

    @Test
    void healthAndDocumentationStayOpen() throws Exception {
        call(HttpMethod.GET, "/actuator/health", null).andExpect(status().isOk());
        call(HttpMethod.GET, "/v3/api-docs", null).andExpect(status().isOk());
    }
}
