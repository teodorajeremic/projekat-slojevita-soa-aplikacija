package rs.ac.fink.voznipark.exception;


 // osnova za greske koje servis namerno baca, svaka nosi HTTP status,
 // a ApiExceptionMapper je pretvara u jedinstveni JSON format greske
public abstract class ApiException extends RuntimeException {

    private final int status;

    protected ApiException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}
