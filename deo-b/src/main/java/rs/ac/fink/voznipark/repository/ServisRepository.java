package rs.ac.fink.voznipark.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rs.ac.fink.voznipark.entity.Servis;

import java.util.Optional;

// pristup tabeli servis (u delu A: ServisDao)
public interface ServisRepository extends JpaRepository<Servis, Integer> {

    // servis vozila koji je u toku (zavrsetak je jos NULL)
    Optional<Servis> findByVozilo_IdAndZavrsetakIsNull(Integer voziloId);
}
