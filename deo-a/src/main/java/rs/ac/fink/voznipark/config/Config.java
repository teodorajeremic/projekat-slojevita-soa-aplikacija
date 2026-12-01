package rs.ac.fink.voznipark.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

// cita podesavanja iz src/main/resources/app.properties
public final class Config {

    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = Config.class.getResourceAsStream("/app.properties")) {
            PROPS.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Config() {
    }

    public static String get(String key) {
        return PROPS.getProperty(key);
    }
}
