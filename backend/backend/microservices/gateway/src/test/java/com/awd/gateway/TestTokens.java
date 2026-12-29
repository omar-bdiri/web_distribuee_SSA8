package com.awd.gateway;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

/** Replaces Keycloak in the tests: the text of the token is the role ("admin", "user", "service" = no role). */
@TestConfiguration
class TestTokens {

    @Bean
    ReactiveJwtDecoder jwtDecoder() {
        return token -> {
            Jwt.Builder jwt = Jwt.withTokenValue(token).header("alg", "RS256").subject(token);
            return switch (token) {
                case "admin", "user" -> Mono.just(jwt.claim("resource_access",
                        Map.of("gateway", Map.of("roles", List.of(token)))).build());
                case "service" -> Mono.just(jwt.build());
                default -> Mono.error(new BadJwtException("invalid token"));
            };
        };
    }
}
