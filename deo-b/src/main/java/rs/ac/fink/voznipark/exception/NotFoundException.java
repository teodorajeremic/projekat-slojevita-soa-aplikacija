package rs.ac.fink.voznipark.exception;

// 404: trazeni entitet ne postoji
public class NotFoundException extends RuntimeException {

    public NotFoundException(String entity, Object id) {
        super(entity + " sa id " + id + " ne postoji");
    }
}
