package esprit.canditature.exception;

/** The candidate or the job does not exist in its microservice. */
public class RemoteNotFoundException extends RuntimeException {

    public RemoteNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
