package com.awd.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Part 3, method 1: lb:// asks Eureka for the instances and balances the load.
 * Same CANDIDAT and JOB targets as application-dynamic.properties (method 2). Active with the profile "dynamic-java".
 */
@Configuration
@Profile("dynamic-java")
public class DynamicRoutesConfig {

    @Bean
    public RouteLocator gatewayRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                // Public path /candidat/1 becomes /api/candidates/1 in the microservice
                .route("CANDIDAT", r -> r.path("/candidat/**")
                        .filters(f -> f.rewritePath("^/candidat(?<rest>/.*)?$", "/api/candidates${rest}"))
                        .uri("lb://candidat"))
                .route("JOB", r -> r.path("/jobs/**")
                        .filters(f -> f.rewritePath("^/jobs(?<rest>/.*)?$", "/api/jobs${rest}"))
                        .uri("lb://job"))
                .build();
    }
}
