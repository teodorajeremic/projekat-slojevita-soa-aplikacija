package rs.ac.fink.voznipark.exception;

// 404: trazeni entitet ne postoji
public class NotFoundException extends ApiException {

    public NotFoundException(String entity, Object id) {
        super(404, entity + " sa id " + id + " ne postoji");
    }
}
