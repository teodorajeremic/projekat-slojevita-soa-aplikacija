package rs.ac.fink.voznipark.exception;

// omotac za SQLException, da servis ne bi morao da deklarise checked izuzetke (SQLException koje bacaju sve JDBC metode)
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataAccessException(Throwable cause) {
        super("Greska u radu sa bazom: " + cause.getMessage(), cause);
    }
}
