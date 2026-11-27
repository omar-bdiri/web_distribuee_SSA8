package com.esprit.job;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/jobs")
@Tag(name = "Job", description = "Gestion des offres d'emploi")
public class JobController {

    @Value("${server.port}")
    private String port;

    private final Map<String, String[]> data = Map.of(
            "1", new String[]{"Développeur Java", "Vermeg"},
            "2", new String[]{"Ingénieur DevOps", "Sofrecom"},
            "3", new String[]{"Data Analyst", "Orange Tunisie"});

    @Operation(summary = "Lister les offres")
    @GetMapping
    public List<JobDto> getAll() {
        return data.entrySet().stream()
                .map(e -> new JobDto(e.getKey(), e.getValue()[0], e.getValue()[1], port))
                .toList();
    }

    @Operation(summary = "Récupérer une offre par ID")
    @ApiResponse(responseCode = "200", description = "Offre trouvée")
    @ApiResponse(responseCode = "404", description = "Offre introuvable")
    @GetMapping("/{id}")
    public JobDto getJob(@PathVariable String id) {
        String[] j = data.get(id);
        if (j == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Offre introuvable");
        }
        return new JobDto(id, j[0], j[1], port);
    }
}
