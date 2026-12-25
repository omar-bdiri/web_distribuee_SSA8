package esprit.canditature.feignClient;

import esprit.canditature.dto.JobDto;
import esprit.canditature.exception.RemoteNotFoundException;
import feign.codec.DecodeException;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * Bonus: used when job cannot be reached. The job is returned with its id only and
 * available = null (unknown): applications can still be read, but not created.
 */
@Component
public class JobClientFallbackFactory implements FallbackFactory<JobClient> {

    @Override
    public JobClient create(Throwable cause) {
        // job did answer: these errors must stay a 404 and a 502
        if (cause instanceof RemoteNotFoundException notFound) {
            throw notFound;
        }
        if (cause instanceof DecodeException unreadable) {
            throw unreadable;
        }
        return id -> new JobDto(id, "Offre momentanément indisponible", null, null, null);
    }
}
