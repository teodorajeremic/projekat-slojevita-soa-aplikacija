package rs.ac.fink.voznipark.exception;

// 409: krsenje poslovnog pravila (preklapanje termina, vozilo na servisu, ...)
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
