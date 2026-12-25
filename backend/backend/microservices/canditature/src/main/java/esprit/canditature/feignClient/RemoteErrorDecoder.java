package esprit.canditature.feignClient;

import esprit.canditature.exception.RemoteNotFoundException;
import feign.FeignException;
import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.stereotype.Component;

/** Bonus: turns the 404 of candidat or job into a business exception. Used by all Feign clients. */
@Component
public class RemoteErrorDecoder implements ErrorDecoder {

    private final ErrorDecoder defaultDecoder = new Default();

    @Override
    public Exception decode(String methodKey, Response response) {
        Exception exception = defaultDecoder.decode(methodKey, response);
        if (exception instanceof FeignException.NotFound) {
            String resource = methodKey.startsWith("CandidatClient") ? "Candidat" : "Job";
            return new RemoteNotFoundException(resource + " introuvable", exception);
        }
        return exception;
    }
}
