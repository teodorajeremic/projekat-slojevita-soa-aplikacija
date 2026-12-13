package rs.ac.fink.voznipark.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import rs.ac.fink.voznipark.entity.StatusVozila;
import rs.ac.fink.voznipark.entity.Vozilo;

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
}
