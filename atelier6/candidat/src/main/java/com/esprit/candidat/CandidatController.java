package com.esprit.candidat;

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
@RequestMapping("/candidat")
@Tag(name = "Candidat", description = "Gestion des candidats")
public class CandidatController {

    // Port de l'instance qui répond : pratique pour observer le load balancing
    @Value("${server.port}")
    private String port;

    private final Map<String, String[]> data = Map.of(
            "1", new String[]{"Ben Ali Sarra", "sarra@mail.com"},
            "2", new String[]{"Trabelsi Yassine", "yassine@mail.com"},
            "3", new String[]{"Gharbi Amira", "amira@mail.com"});

    @Operation(summary = "Lister les candidats")
    @GetMapping
    public List<CandidatDto> getAll() {
        return data.entrySet().stream()
                .map(e -> new CandidatDto(e.getKey(), e.getValue()[0], e.getValue()[1], port))
                .toList();
    }

    @Operation(summary = "Récupérer un candidat par ID")
    @ApiResponse(responseCode = "200", description = "Candidat trouvé")
    @ApiResponse(responseCode = "404", description = "Candidat introuvable")
    @GetMapping("/{id}")
    public CandidatDto getCandidat(@PathVariable String id) {
        String[] c = data.get(id);
        if (c == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidat introuvable");
        }
        return new CandidatDto(id, c[0], c[1], port);
    }
}
