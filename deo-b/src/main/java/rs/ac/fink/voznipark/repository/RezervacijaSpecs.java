package rs.ac.fink.voznipark.repository;

import org.springframework.data.jpa.domain.Specification;
import rs.ac.fink.voznipark.entity.Rezervacija;
import rs.ac.fink.voznipark.entity.StatusRezervacije;

// filteri za listu rezervacija (u delu A: metoda where u RezervacijaDao)
// isto kao VoziloSpecs
public final class RezervacijaSpecs {

    private RezervacijaSpecs() {
    }

    // WHERE vozilo_id = ?   (root.get("vozilo").get("id") je id vozila iz veze @ManyToOne)
    public static Specification<Rezervacija> zaVozilo(Integer voziloId) {
        return (root, query, cb) -> voziloId == null ? null : cb.equal(root.get("vozilo").get("id"), voziloId);
    }

    // WHERE status = ?
    public static Specification<Rezervacija> imaStatus(StatusRezervacije status) {
        return (root, query, cb) -> status == null ? null : cb.equal(root.get("status"), status);
    }
}
