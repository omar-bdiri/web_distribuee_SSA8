package com.awd.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

/** First control: valid token for every route, then simple rules by URL. The first matching rule wins. */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private static final String CLIENT_ID = "gateway";
    private static final String[] CANDIDAT = {"/candidat/**", "/api/candidates/**", "/api/addresses/**"};
    private static final String[] JOB = {"/jobs/**", "/api/jobs/**", "/api/categories/**"};

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchange -> exchange
                        .pathMatchers("/eureka/**", "/actuator/health", "/actuator/info").permitAll()
                        // Swagger portal and documentation of the services
                        .pathMatchers("/swagger-ui.html", "/webjars/**", "/v3/api-docs/**", "/*/v3/api-docs").permitAll()
                        .pathMatchers(HttpMethod.GET, CANDIDAT).hasAnyRole("user", "admin")
                        .pathMatchers(CANDIDAT).hasRole("admin")
                        .pathMatchers(HttpMethod.GET, JOB).authenticated()
                        .pathMatchers(JOB).hasRole("admin")
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter())))
                .build();
    }

    private static ReactiveJwtAuthenticationConverter jwtConverter() {
        ReactiveJwtAuthenticationConverter converter = new ReactiveJwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::roles);
        return converter;
    }

    /** Spring does not read resource_access itself: admin becomes ROLE_admin, user becomes ROLE_user. */
    private static Flux<GrantedAuthority> roles(Jwt jwt) {
        Map<String, Map<String, List<String>>> access = jwt.getClaim("resource_access");
        if (access == null || !access.containsKey(CLIENT_ID)) {
            return Flux.empty();
        }
        return Flux.fromIterable(access.get(CLIENT_ID).getOrDefault("roles", List.of()))
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role));
    }
}
