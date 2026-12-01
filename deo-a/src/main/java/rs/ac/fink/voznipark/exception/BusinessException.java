package rs.ac.fink.voznipark.exception;

// 409: krsenje poslovnog pravila (preklapanje termina, vozilo na servisu, ...)
public class BusinessException extends ApiException {

    public BusinessException(String message) {
        super(409, message);
    }
}
