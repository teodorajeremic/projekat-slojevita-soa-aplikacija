package rs.ac.fink.voznipark;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Deo B: Spring Boot aplikacija
// @SpringBootApplication ukljucuje automatsko podesavanje (baza, JPA, web server)
// i pronalazi sve klase sa anotacijama (@RestController, @Service, repozitorijume) u ovom paketu i ispod njega
// Za razliku od Dela A ne pravimo objekte sa new: Spring ih pravi i povezuje sam
@SpringBootApplication
public class VozniParkApplication {

    public static void main(String[] args) {
        SpringApplication.run(VozniParkApplication.class, args);
    }
}
