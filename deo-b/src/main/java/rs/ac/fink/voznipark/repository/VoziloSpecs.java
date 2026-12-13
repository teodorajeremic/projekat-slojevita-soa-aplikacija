package rs.ac.fink.voznipark.repository;

import org.springframework.data.jpa.domain.Specification;
import rs.ac.fink.voznipark.entity.Kategorija;
import rs.ac.fink.voznipark.entity.StatusVozila;
import rs.ac.fink.voznipark.entity.Vozilo;

// filteri za listu vozila (u delu A: metoda where u VoziloDao)
// svaki filter je jedan uslov u WHERE delu
// (root, query, cb) -> ... je kratko zapisana metoda koju Spring poziva kad pravi upit:
//   root = tabela vozilo, cb = "graditelj" uslova (equal, like, greaterThan...)
public final class VoziloSpecs {

    private VoziloSpecs() {
    }

    // WHERE status = ?
    public static Specification<Vozilo> imaStatus(StatusVozila status) {
        return (root, query, cb) -> status == null ? null : cb.equal(root.get("status"), status);
    }

    // WHERE kategorija = ?
    public static Specification<Vozilo> imaKategoriju(Kategorija kategorija) {
        return (root, query, cb) -> kategorija == null ? null : cb.equal(root.get("kategorija"), kategorija);
    }
}
