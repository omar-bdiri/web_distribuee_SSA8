package com.awd.gateway;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** The two methods (Java class, properties) must target the same microservices. */
class RouteProfilesTests {

    @ParameterizedTest
    @CsvSource({
            "static,       http://localhost:8081, http://localhost:8082",
            "static-java,  http://localhost:8081, http://localhost:8082",
            "dynamic,      lb://candidat,         lb://job",
            "dynamic-java, lb://candidat,         lb://job"
    })
    void routesOfEachProfile(String profile, String candidatUri, String jobUri) {
        try (var context = new SpringApplicationBuilder(GatewayApplication.class)
                .run("--spring.profiles.active=" + profile, "--server.port=0", "--eureka.client.enabled=false")) {
            Map<String, String> routes = context.getBean("cachedCompositeRouteLocator", RouteLocator.class)
                    .getRoutes().collectMap(Route::getId, route -> route.getUri().toString()).block();

            assertThat(routes).containsEntry("CANDIDAT", candidatUri).containsEntry("JOB", jobUri);
        }
    }
}
