package rs.ac.fink.voznipark.exception;

// 400: neispravan zahtev koji ne hvata Bean Validation
// (nepoznat status u ?status=, page/size van opsega, provere termina rezervacije)
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }
}
