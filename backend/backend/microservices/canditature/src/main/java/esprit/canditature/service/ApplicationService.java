package esprit.canditature.service;

import esprit.canditature.dto.ApplicationDetails;
import esprit.canditature.dto.ApplicationRequest;
import esprit.canditature.dto.ApplicationResponse;
import esprit.canditature.dto.ApplicationUpdate;
import esprit.canditature.dto.JobDto;
import esprit.canditature.entity.Application;
import esprit.canditature.feignClient.CandidatClient;
import esprit.canditature.feignClient.JobClient;
import esprit.canditature.repository.ApplicationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
public class ApplicationService {

    private final ApplicationRepository repository;
    private final CandidatClient candidatClient;
    private final JobClient jobClient;

    public ApplicationService(ApplicationRepository repository, CandidatClient candidatClient, JobClient jobClient) {
        this.repository = repository;
        this.candidatClient = candidatClient;
        this.jobClient = jobClient;
    }

    /** Rule 5 (date not in the future) is checked before, by the validation of ApplicationRequest. */
    public ApplicationResponse create(ApplicationRequest request) {
        // Rules 1 and 2: the candidate and the job must exist (404 otherwise, see RemoteErrorDecoder)
        candidatClient.findById(request.candidateId());
        JobDto job = jobClient.findById(request.jobId());

        if (job.available() == null) { // answer of the fallback: rule 3 cannot be checked
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Microservice job momentanément indisponible");
        }
        // Rule 3
        if (!job.available()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce job n'est plus disponible");
        }
        // Rule 4
        if (repository.existsByCandidateIdAndJobId(request.candidateId(), request.jobId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce candidat a déjà postulé à ce job");
        }

        LocalDate date = request.applicationDate() != null ? request.applicationDate() : LocalDate.now();
        return ApplicationResponse.from(repository.save(
                new Application(request.candidateId(), request.jobId(), request.motivation(), date)));
    }

    public List<ApplicationResponse> search(Long candidateId, Long jobId) {
        return repository.search(candidateId, jobId).stream().map(ApplicationResponse::from).toList();
    }

    public ApplicationDetails findDetails(Long id) {
        Application application = get(id);
        return new ApplicationDetails(application.getId(), application.getMotivation(), application.getApplicationDate(),
                candidatClient.findById(application.getCandidateId()),
                jobClient.findById(application.getJobId()));
    }

    public ApplicationResponse update(Long id, ApplicationUpdate request) {
        Application application = get(id);
        if (request.motivation() != null) {
            application.setMotivation(request.motivation());
        }
        if (request.applicationDate() != null) {
            application.setApplicationDate(request.applicationDate());
        }
        return ApplicationResponse.from(repository.save(application));
    }

    public void delete(Long id) {
        repository.delete(get(id));
    }

    private Application get(Long id) {
        return repository.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidature introuvable"));
    }
}
