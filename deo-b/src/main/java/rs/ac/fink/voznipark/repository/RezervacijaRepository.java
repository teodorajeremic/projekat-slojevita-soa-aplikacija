package rs.ac.fink.voznipark.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rs.ac.fink.voznipark.entity.Rezervacija;
import rs.ac.fink.voznipark.entity.StatusRezervacije;

// pristup tabeli rezervacija (u delu A: RezervacijaDao)
// za sada samo ono sto treba brisanju vozila
public interface RezervacijaRepository extends JpaRepository<Rezervacija, Integer> {

    // da li vozilo ima rezervaciju u datom statusu
    boolean existsByVozilo_IdAndStatus(Integer voziloId, StatusRezervacije status);
}
