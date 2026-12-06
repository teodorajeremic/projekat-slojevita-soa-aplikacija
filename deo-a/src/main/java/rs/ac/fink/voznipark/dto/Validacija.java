package rs.ac.fink.voznipark.dto;

import rs.ac.fink.voznipark.exception.ValidationException;

import java.util.LinkedHashMap;
import java.util.Map;

// rucna provera polja zahteva
// skuplja sve greske, pa ih vraca zajedno
// u delu B ce isto raditi Bean Validation anotacije

public class Validacija {

    private final Map<String, String> errors = new LinkedHashMap<>();

    // pbavezan tekst, najvise max znakova
    public Validacija tekst(String polje, String vrednost, int max) {
        if (vrednost == null || vrednost.isBlank()) {
            errors.put(polje, "Polje je obavezno");
        } else if (vrednost.length() > max) {
            errors.put(polje, "Najvise " + max + " znakova");
        }
        return this;
    }

    // obavezan ceo broj u opsegu [min, max]
    public Validacija broj(String polje, Integer vrednost, int min, int max) {
        if (vrednost == null) {
            errors.put(polje, "Polje je obavezno");
        } else if (vrednost < min || vrednost > max) {
            errors.put(polje, "Vrednost mora biti izmedju " + min + " i " + max);
        }
        return this;
    }

    // obavezno polje bilo kog tipa
    public Validacija obavezno(String polje, Object vrednost) {
        if (vrednost == null) {
            errors.put(polje, "Polje je obavezno");
        }
        return this;
    }

    public void proveri() {
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }
}
