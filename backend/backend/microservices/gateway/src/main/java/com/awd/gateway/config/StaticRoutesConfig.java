package com.awd.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Part 2, method 1: fixed addresses, Eureka is not used to find the services.
 * Same CANDIDAT and JOB targets as application-static.properties (method 2). Active with the profile "static-java".
 */
@Configuration
@Profile("static-java")
public class StaticRoutesConfig {

    @Bean
    public RouteLocator gatewayRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                // Public path /candidat/1 becomes /api/candidates/1 in the microservice
                .route("CANDIDAT", r -> r.path("/candidat/**")
                        .filters(f -> f.rewritePath("^/candidat(?<rest>/.*)?$", "/api/candidates${rest}"))
                        .uri("http://localhost:8081"))
                .route("JOB", r -> r.path("/jobs/**")
                        .filters(f -> f.rewritePath("^/jobs(?<rest>/.*)?$", "/api/jobs${rest}"))
                        .uri("http://localhost:8082"))
                .build();
    }
}
