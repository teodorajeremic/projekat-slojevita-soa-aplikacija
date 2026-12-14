package rs.ac.fink.voznipark;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import rs.ac.fink.voznipark.dto.CreateRezervacijaRequest;
import rs.ac.fink.voznipark.dto.CreateVoziloRequest;
import rs.ac.fink.voznipark.dto.RezervacijaDto;
import rs.ac.fink.voznipark.dto.VracanjeRequest;
import rs.ac.fink.voznipark.entity.Kategorija;
import rs.ac.fink.voznipark.entity.Korisnik;
import rs.ac.fink.voznipark.entity.StatusVozila;
import rs.ac.fink.voznipark.entity.Vozilo;
import rs.ac.fink.voznipark.exception.BusinessException;
import rs.ac.fink.voznipark.exception.ValidationException;
import rs.ac.fink.voznipark.repository.KorisnikRepository;
import rs.ac.fink.voznipark.repository.VoziloRepository;
import rs.ac.fink.voznipark.service.RezervacijaService;
import rs.ac.fink.voznipark.service.VoziloService;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// testovi na GRANICAMA poslovnih pravila za moj indeks 309 (c = 9):
//   prag za servis 14.000 km, najduzi termin 4 dana, najvise 2 aktivne rezervacije, kapacitet 19 vozila
// za svako pravilo: vrednost tacno na granici prolazi, a prva sledeca ne prolazi
//
// granice su NAMERNO napisane kao brojevi, a ne kao konstante iz PoslovnaPravila:
// ako se promeni C u PoslovnaPravila, ovi testovi padaju i tako pokazuju da se pravilo promenilo
//
// @SpringBootTest: cela aplikacija i prava baza, servisi se pozivaju direktno
// @Transactional na klasi: svaki test se na kraju ponistava (rollback), baza ostaje ista
@SpringBootTest
@Transactional
class PoslovnaPravilaTest {

    static final LocalDateTime POCETAK = LocalDateTime.of(2030, 6, 1, 9, 0);

    @Autowired RezervacijaService rezervacijaService;
    @Autowired VoziloService voziloService;
    @Autowired VoziloRepository voziloRepository;
    @Autowired KorisnikRepository korisnikRepository;

    // prag za servis: 14.000 km od poslednjeg servisa

    @Test
    void vracanjeNa13999kmOdServisaOstavljaVoziloDostupno() {
        Vozilo v = vozilo("TEST-309-P1");   // 1.000 km, poslednji servis na 1.000 km
        RezervacijaDto r = rezervisi(v, korisnik("test309_p1"), POCETAK, POCETAK.plusDays(1));

        rezervacijaService.vrati(r.id(), new VracanjeRequest(1_000 + 13_999));

        assertThat(voziloRepository.findById(v.getId()).orElseThrow().getStatus())
                .isEqualTo(StatusVozila.DOSTUPNO);
    }

    @Test
    void vracanjeNaTacno14000kmOdServisaSaljeVoziloNaServis() {
        Vozilo v = vozilo("TEST-309-P2");
        RezervacijaDto r = rezervisi(v, korisnik("test309_p2"), POCETAK, POCETAK.plusDays(1));

        rezervacijaService.vrati(r.id(), new VracanjeRequest(1_000 + 14_000));

        assertThat(voziloRepository.findById(v.getId()).orElseThrow().getStatus())
                .isEqualTo(StatusVozila.NA_SERVISU);
    }

    // najduzi termin: 4 dana

    @Test
    void terminOdTacno4DanaProlazi() {
        RezervacijaDto r = rezervisi(vozilo("TEST-309-T1"), korisnik("test309_t1"),
                POCETAK, POCETAK.plusDays(4));

        assertThat(r.id()).isPositive();
    }

    @Test
    void terminDuziOd4DanaDaje400() {
        Vozilo v = vozilo("TEST-309-T2");
        Korisnik k = korisnik("test309_t2");

        assertThatThrownBy(() -> rezervisi(v, k, POCETAK, POCETAK.plusDays(4).plusMinutes(1)))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("najvise 4 dana");
    }

    // jedan korisnik: najvise 2 aktivne rezervacije

    @Test
    void trecaAktivnaRezervacijaKorisnikaDaje409() {
        Vozilo v = vozilo("TEST-309-K1");
        Korisnik k = korisnik("test309_k1");

        // prve dve prolaze (isto vozilo, termini se ne preklapaju)
        rezervisi(v, k, POCETAK, POCETAK.plusDays(1));
        rezervisi(v, k, POCETAK.plusDays(2), POCETAK.plusDays(3));

        assertThatThrownBy(() -> rezervisi(v, k, POCETAK.plusDays(4), POCETAK.plusDays(5)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("vec ima 2 aktivne");
    }

    // kapacitet voznog parka: 19 vozila koja nisu otpisana

    @Test
    void devetnaestoVoziloProlaziADvadesetoDaje409() {
        long uParku = voziloRepository.countByStatusNot(StatusVozila.OTPISANO);
        assertThat(uParku).as("test ocekuje manje od 19 vozila u bazi; resetuj bazu").isLessThan(19);

        // dopuni vozni park do 18 vozila (direktno preko repozitorijuma, bez pravila)
        for (long i = uParku; i < 18; i++) {
            vozilo("TEST-309-F" + i);
        }

        // 19. vozilo kroz servis prolazi
        voziloService.create(new CreateVoziloRequest("TEST-309-19", "Test", "Test", 2024,
                Kategorija.PUTNICKO, 1_000));

        // 20. ne prolazi
        assertThatThrownBy(() -> voziloService.create(new CreateVoziloRequest("TEST-309-20", "Test", "Test",
                2024, Kategorija.PUTNICKO, 1_000)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("najvise 19 vozila");
    }

    // pom

    private RezervacijaDto rezervisi(Vozilo v, Korisnik k, LocalDateTime pocetak, LocalDateTime kraj) {
        return rezervacijaService.create(new CreateRezervacijaRequest(v.getId(), k.getId(), pocetak, kraj));
    }

    private Vozilo vozilo(String registracija) {
        Vozilo v = new Vozilo();
        v.setRegistracija(registracija);
        v.setMarka("Test");
        v.setModel("Granice");
        v.setGodinaProizvodnje(2024);
        v.setKategorija(Kategorija.PUTNICKO);
        v.setStatus(StatusVozila.DOSTUPNO);
        v.setKilometraza(1_000);
        v.setKmPoslednjegServisa(1_000);
        return voziloRepository.save(v);
    }

    private Korisnik korisnik(String korisnickoIme) {
        Korisnik k = new Korisnik();
        k.setKorisnickoIme(korisnickoIme);
        k.setImePrezime("Test Korisnik");
        k.setEmail(korisnickoIme + "@test.rs");
        return korisnikRepository.save(k);
    }
}
