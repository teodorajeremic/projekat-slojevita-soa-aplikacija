package rs.ac.fink.voznipark;

import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.server.ServerProperties;
import rs.ac.fink.voznipark.rest.GlobalExceptionMapper;
import rs.ac.fink.voznipark.rest.ObjectMapperProvider;
import rs.ac.fink.voznipark.rest.RezervacijaRest;
import rs.ac.fink.voznipark.rest.VoziloRest;

// JAX-RS aplikacija: spisak REST resursa i provajdera
public class AppConfig extends ResourceConfig {

    public AppConfig() {
        // WADL (automatski XML opis API-ja) nam ne treba
        property(ServerProperties.WADL_FEATURE_DISABLE, true);

        // Jackson bez njegovih ugradjenih mapera gresaka, da i greske u JSON-u prodju kroz nas maper
        register(JacksonFeature.withoutExceptionMappers());
        register(ObjectMapperProvider.class);
        register(GlobalExceptionMapper.class);

        // REST resursi
        register(VoziloRest.class);
        register(RezervacijaRest.class);
    }
}
