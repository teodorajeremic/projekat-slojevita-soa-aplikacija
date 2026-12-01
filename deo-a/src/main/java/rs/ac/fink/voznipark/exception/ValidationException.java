package rs.ac.fink.voznipark.exception;

import java.util.Map;

// 400: neispravni podaci
public class ValidationException extends ApiException {

    private final Map<String, String> errors;

    public ValidationException(Map<String, String> errors) {
        super(400, "Neispravni podaci u zahtevu");
        this.errors = Map.copyOf(errors);
    }

    public ValidationException(String message) {
        super(400, message);
        this.errors = null;
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
