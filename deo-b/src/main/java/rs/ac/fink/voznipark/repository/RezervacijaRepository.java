package rs.ac.fink.voznipark.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import rs.ac.fink.voznipark.entity.Rezervacija;
import rs.ac.fink.voznipark.entity.StatusRezervacije;

import java.time.LocalDateTime;

// pristup tabeli rezervacija (u delu A: RezervacijaDao)
// JpaSpecificationExecutor: lista sa filterima, kao kod vozila
public interface RezervacijaRepository extends JpaRepository<Rezervacija, Integer>,
        JpaSpecificationExecutor<Rezervacija> {

    // da li vozilo ima rezervaciju u datom statusu (otpis vozila)
    boolean existsByVozilo_IdAndStatus(Integer voziloId, StatusRezervacije status);

    // koliko rezervacija u datom statusu ima korisnik (pravilo: najvise 2 aktivne)
    long countByKorisnik_IdAndStatus(Integer korisnikId, StatusRezervacije status);

    // broj rezervacija vozila koje se preklapaju sa terminom [pocetak, kraj)
    // isti uslov kao u delu A: postojeci.pocetak < novi.kraj I postojeci.kraj > novi.pocetak
    // @Query: upit pisemo sami, ali u JPQL-u, nad klasama i poljima (Rezervacija, r.vozilo.id),
    // a ne nad tabelama i kolonama
    // Hibernate ga prevodi u SQL
    @Query("SELECT COUNT(r) FROM Rezervacija r "
            + "WHERE r.vozilo.id = :voziloId AND r.status = :status "
            + "AND r.pocetak < :kraj AND r.kraj > :pocetak")
    long countPreklapanja(@Param("voziloId") Integer voziloId,
                          @Param("status") StatusRezervacije status,
                          @Param("pocetak") LocalDateTime pocetak,
                          @Param("kraj") LocalDateTime kraj);
}
