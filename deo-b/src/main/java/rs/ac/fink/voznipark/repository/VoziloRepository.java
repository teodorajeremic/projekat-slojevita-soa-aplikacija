package rs.ac.fink.voznipark.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import rs.ac.fink.voznipark.entity.StatusVozila;
import rs.ac.fink.voznipark.entity.Vozilo;

import java.util.Optional;

// pristup tabeli vozilo (u delu A: VoziloDao)
// JpaRepository vec ima findById, findAll, save, count...
// ovde dodajemo samo ono sto nam jos treba.
// Spring sam pravi SQL iz IMENA metode (izvedeni upiti)
// JpaSpecificationExecutor omogucava findAll(Specification, Pageable) za filtere
public interface VoziloRepository extends JpaRepository<Vozilo, Integer>, JpaSpecificationExecutor<Vozilo> {

    // da li postoji vozilo sa tom registracijom (dodavanje)
    boolean existsByRegistracija(String registracija);

    // da li registraciju ima neko DRUGO vozilo (izmena)
    boolean existsByRegistracijaAndIdNot(String registracija, Integer id);

    // broj vozila koja nisu u datom statusu: countByStatusNot(OTPISANO) = vozila u voznom parku
    long countByStatusNot(StatusVozila status);

    // ZASTITA REZERVACIJE OD ISTOVREMENIH ZAHTEVA
    // obe metode ucitavaju jedno vozilo, kao findById, a razlikuju se samo po @Lock

    // PESIMISTICKA: Hibernate pravi SELECT ... FOR UPDATE (u delu A: VoziloDao.findByIdForUpdate)
    // red vozila je zakljucan do kraja transakcije
    // drugi zahtev za isto vozilo ceka na ovom upitu
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM Vozilo v WHERE v.id = :id")
    Optional<Vozilo> findByIdPesimisticki(@Param("id") Integer id);

    // OPTIMISTICKA: obican SELECT, nista se ne zakljucava
    // FORCE_INCREMENT znaci: na kraju transakcije povecaj version vozila, iako se vozilo nije menjalo
    // Hibernate tada pravi: UPDATE vozilo SET version = ? WHERE vozilo_id = ? AND version = ?
    // ako je neko drugi u medjuvremenu vec povecao verziju, UPDATE ne nadje red i cela transakcija
    // se ponistava (u delu A: VoziloDao.povecajVerziju)
    // radi samo zato sto Vozilo ima polje sa @Version
    @Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
    @Query("SELECT v FROM Vozilo v WHERE v.id = :id")
    Optional<Vozilo> findByIdOptimisticki(@Param("id") Integer id);
}
