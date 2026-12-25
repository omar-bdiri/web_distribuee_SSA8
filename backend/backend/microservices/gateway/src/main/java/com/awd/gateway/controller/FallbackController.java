package com.awd.gateway.controller;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.Map;

/** Bonus: answer given by the gateway when Candidat is not available. */
@RestController
public class FallbackController {

    @RequestMapping("/fallback/candidat")
    public Mono<ResponseEntity<Map<String, Object>>> candidatFallback(HttpMethod method) {
        // A write that was not done must not look like a success
        HttpStatus status = method == HttpMethod.GET ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE;
        return Mono.just(ResponseEntity.status(status).body(Map.of(
                "message", "Service Candidat temporairement indisponible",
                "degraded", true)));
    }
}
