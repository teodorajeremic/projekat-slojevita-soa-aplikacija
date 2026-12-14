package rs.ac.fink.voznipark.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rs.ac.fink.voznipark.entity.Korisnik;

// pristup tabeli korisnik (u delu A: KorisnikDao)
// dovoljno je ono sto vec ima JpaRepository (findById)
public interface KorisnikRepository extends JpaRepository<Korisnik, Integer> {
}
