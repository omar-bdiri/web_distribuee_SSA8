package esprit.canditature.exception;

import feign.FeignException;
import feign.codec.DecodeException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Returns errors as "application/problem+json", like candidat and job.
 * The circuit breaker wraps the Feign exceptions: Spring also looks at the cause, so they are found here.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler
    public ProblemDetail remoteNotFound(RemoteNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    /** The service answered, but its JSON does not match our DTO. */
    @ExceptionHandler
    public ProblemDetail remoteUnreadable(DecodeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "Réponse illisible du microservice distant");
    }

    /** Candidat refused the token of the user: missing or expired (401), or without the right role (403). */
    @ExceptionHandler({FeignException.Unauthorized.class, FeignException.Forbidden.class})
    public ProblemDetail remoteRefused(FeignException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(e.status()),
                e.status() == 401 ? "Token absent ou invalide" : "Rôle insuffisant");
    }

    /**
     * Service stopped or missing from Eureka: FeignException, and RetryableException which extends it.
     * CallNotPermittedException: the circuit is open.
     */
    @ExceptionHandler({FeignException.class, CallNotPermittedException.class})
    public ProblemDetail remoteUnavailable(Exception e) {
        logger.warn("Remote call failed", e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Microservice distant momentanément indisponible");
    }

    /** Two identical requests at the same time: the unique constraint refuses the second one. */
    @ExceptionHandler
    public ProblemDetail duplicate(DataIntegrityViolationException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Ce candidat a déjà postulé à ce job");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError error : e.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        e.getBody().setDetail("Données invalides");
        e.getBody().setProperty("errors", errors);
        return handleExceptionInternal(e, e.getBody(), headers, status, request);
    }
}
