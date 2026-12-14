package rs.ac.fink.voznipark.repository;

import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import rs.ac.fink.voznipark.entity.Kategorija;
import rs.ac.fink.voznipark.entity.Korisnik;
import rs.ac.fink.voznipark.entity.Rezervacija;
import rs.ac.fink.voznipark.entity.StatusRezervacije;
import rs.ac.fink.voznipark.entity.StatusVozila;
import rs.ac.fink.voznipark.entity.Vozilo;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

// @DataJpaTest: podize samo JPA sloj (entiteti + repozitorijumi), bez web-a i servisa
// replace = NONE: koristi nasu MySQL bazu iz application.yml, a ne ugradjenu test bazu
// svaki test je jedna transakcija koja se na kraju ponistava (rollback), pa baza ostaje ista
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class RezervacijaRepositoryTest {

    // termin postojece rezervacije u testovima: 1.3.2030. od 10 do 12 casova
    static final LocalDateTime POCETAK = LocalDateTime.of(2030, 3, 1, 10, 0);
    static final LocalDateTime KRAJ = LocalDateTime.of(2030, 3, 1, 12, 0);

    @Autowired
    RezervacijaRepository rezervacije;

    // TestEntityManager: za upis test podataka i za flush/clear
    @Autowired
    TestEntityManager em;

    Vozilo vozilo;
    Korisnik korisnik;

    // pre svakog testa: jedno novo vozilo i jedan novi korisnik
    @BeforeEach
    void pripremi() {
        vozilo = new Vozilo();
        vozilo.setRegistracija("TEST-309-R");
        vozilo.setMarka("Test");
        vozilo.setModel("Test");
        vozilo.setGodinaProizvodnje(2024);
        vozilo.setKategorija(Kategorija.PUTNICKO);
        vozilo.setStatus(StatusVozila.DOSTUPNO);
        vozilo.setKilometraza(1000);
        vozilo.setKmPoslednjegServisa(0);
        em.persist(vozilo);

        korisnik = new Korisnik();
        korisnik.setKorisnickoIme("test309_repo");
        korisnik.setImePrezime("Test Korisnik");
        korisnik.setEmail("test309_repo@test.rs");
        em.persist(korisnik);
    }

    @Test
    void preklapanjeSeBrojiSamoZaTerminKojiSeStvarnoPreklapa() {
        rezervacija(POCETAK, KRAJ, StatusRezervacije.AKTIVNA);

        // 11-13 se preklapa sa 10-12
        assertThat(rezervacije.countPreklapanja(vozilo.getId(), StatusRezervacije.AKTIVNA,
                POCETAK.plusHours(1), KRAJ.plusHours(1))).isEqualTo(1);

        // 12-14 pocinje tacno kad se 10-12 zavrsava: to NIJE preklapanje
        assertThat(rezervacije.countPreklapanja(vozilo.getId(), StatusRezervacije.AKTIVNA,
                KRAJ, KRAJ.plusHours(2))).isEqualTo(0);
    }

    @Test
    void otkazanaRezervacijaNeZauzimaTermin() {
        rezervacija(POCETAK, KRAJ, StatusRezervacije.OTKAZANA);

        assertThat(rezervacije.countPreklapanja(vozilo.getId(), StatusRezervacije.AKTIVNA,
                POCETAK, KRAJ)).isEqualTo(0);
    }

    @Test
    void brojAktivnihRezervacijaKorisnika() {
        rezervacija(POCETAK, KRAJ, StatusRezervacije.AKTIVNA);
        rezervacija(POCETAK.plusDays(1), KRAJ.plusDays(1), StatusRezervacije.AKTIVNA);
        rezervacija(POCETAK.plusDays(2), KRAJ.plusDays(2), StatusRezervacije.ZAVRSENA);

        assertThat(rezervacije.countByKorisnik_IdAndStatus(korisnik.getId(), StatusRezervacije.AKTIVNA))
                .isEqualTo(2);
    }

    // provera resenja N+1: lista ucitava vozilo odmah (@EntityGraph), a findById ne (LAZY)
    @Test
    void listaUcitavaVoziloOdmahZbogEntityGraph() {
        Rezervacija r = rezervacija(POCETAK, KRAJ, StatusRezervacije.AKTIVNA);
        em.flush();   // upisi u bazu
        em.clear();   // zaboravi sve ucitano, da bi sledeci upiti zaista isli u bazu

        Page<Rezervacija> stranica = rezervacije.findAll(RezervacijaSpecs.zaVozilo(vozilo.getId()),
                PageRequest.of(0, 10));
        assertThat(stranica.getContent()).hasSize(1);
        // isInitialized = da li je vozilo vec ucitano iz baze
        assertThat(Hibernate.isInitialized(stranica.getContent().get(0).getVozilo())).isTrue();

        em.clear();
        Rezervacija jedna = rezervacije.findById(r.getId()).orElseThrow();
        assertThat(Hibernate.isInitialized(jedna.getVozilo())).isFalse();
    }

    // pom: upisuje rezervaciju test vozila i test korisnika
    private Rezervacija rezervacija(LocalDateTime pocetak, LocalDateTime kraj, StatusRezervacije status) {
        Rezervacija r = new Rezervacija();
        r.setVozilo(vozilo);
        r.setKorisnik(korisnik);
        r.setPocetak(pocetak);
        r.setKraj(kraj);
        r.setStatus(status);
        r.setKreirana(LocalDateTime.of(2026, 12, 14, 12, 0));
        return em.persist(r);
    }
}
