package esprit.canditature;

import esprit.canditature.dto.ApplicationDetails;
import esprit.canditature.dto.ApplicationRequest;
import esprit.canditature.dto.ApplicationResponse;
import esprit.canditature.dto.ApplicationUpdate;
import esprit.canditature.dto.Candidate;
import esprit.canditature.feignClient.CandidatClient;
import esprit.canditature.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/mic3/candidature")
public class CandidatureRestApi {

    private final CandidatClient candidatClient;
    private final ApplicationService applicationService;

    public CandidatureRestApi(CandidatClient candidatClient, ApplicationService applicationService) {
        this.candidatClient = candidatClient;
        this.applicationService = applicationService;
    }

    @GetMapping("/hello")
    public String sayHello() {
        return "Hello Im microservice 3!";
    }

    /** Guided demonstration: candidature -> candidat. */
    @GetMapping("/candidat/{id}")
    public Candidate getCandidat(@PathVariable("id") Long id) {
        return candidatClient.findById(id);
    }

    @GetMapping("/applications")
    public List<ApplicationResponse> findAll(@RequestParam(name = "candidateId", required = false) Long candidateId,
                                             @RequestParam(name = "jobId", required = false) Long jobId) {
        return applicationService.search(candidateId, jobId);
    }

    /** The application with its candidate and its job (2 Feign calls). */
    @GetMapping("/applications/{id}")
    public ApplicationDetails findById(@PathVariable("id") Long id) {
        return applicationService.findDetails(id);
    }

    @PostMapping("/applications")
    public ResponseEntity<ApplicationResponse> create(@Valid @RequestBody ApplicationRequest request) {
        ApplicationResponse created = applicationService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/applications/{id}")
    public ApplicationResponse update(@PathVariable("id") Long id, @Valid @RequestBody ApplicationUpdate request) {
        return applicationService.update(id, request);
    }

    @DeleteMapping("/applications/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        applicationService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
