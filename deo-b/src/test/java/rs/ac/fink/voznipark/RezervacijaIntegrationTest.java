package rs.ac.fink.voznipark;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import rs.ac.fink.voznipark.dto.CreateRezervacijaRequest;
import rs.ac.fink.voznipark.entity.Kategorija;
import rs.ac.fink.voznipark.entity.Korisnik;
import rs.ac.fink.voznipark.entity.Rezervacija;
import rs.ac.fink.voznipark.entity.StatusRezervacije;
import rs.ac.fink.voznipark.entity.StatusVozila;
import rs.ac.fink.voznipark.entity.Vozilo;
import rs.ac.fink.voznipark.exception.BusinessException;
import rs.ac.fink.voznipark.repository.KorisnikRepository;
import rs.ac.fink.voznipark.repository.RezervacijaRepository;
import rs.ac.fink.voznipark.repository.RezervacijaSpecs;
import rs.ac.fink.voznipark.repository.ServisRepository;
import rs.ac.fink.voznipark.repository.VoziloRepository;
import rs.ac.fink.voznipark.service.RezervacijaService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// integracioni test kljucne operacije (rezervacija vozila)
// @SpringBootTest podize CELU aplikaciju: kontroler, servis, repozitorijume i pravu MySQL bazu
// zastita je ona iz application.yml (rezervacija.zastita)
// test ne koristi podatke iz data.sql: sam pravi svoje vozilo i korisnike
@SpringBootTest
@AutoConfigureMockMvc
class RezervacijaIntegrationTest {

    static final LocalDateTime POCETAK = LocalDateTime.of(2030, 5, 1, 9, 0);
    static final LocalDateTime KRAJ = LocalDateTime.of(2030, 5, 3, 9, 0);

    @Autowired MockMvc mvc;
    @Autowired RezervacijaService service;
    @Autowired VoziloRepository voziloRepository;
    @Autowired KorisnikRepository korisnikRepository;
    @Autowired RezervacijaRepository rezervacijaRepository;
    @Autowired ServisRepository servisRepository;

    // 1. ceo tok kroz HTTP: rezervacija, zauzet termin, vracanje preko praga, vozilo na servisu
    // @Transactional na testu: sve sto test upise na kraju se ponistava (rollback)
    @Test
    @Transactional
    void rezervacijaPaVracanjePrekoPragaSaljeVoziloNaServis() throws Exception {
        Vozilo v = voziloRepository.save(novoVozilo("IT-309-TOK"));          // 10.000 km, servis na 0
        Korisnik k = korisnikRepository.save(noviKorisnik("it309_tok"));

        // rezervacija prolazi
        String zahtev = json(v.getId(), k.getId(), POCETAK, KRAJ);
        String odgovor = mvc.perform(post("/api/rezervacije").contentType(MediaType.APPLICATION_JSON).content(zahtev))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.registracija").value("IT-309-TOK"))
                .andExpect(jsonPath("$.status").value("AKTIVNA"))
                .andReturn().getResponse().getContentAsString();
        int rezervacijaId = JsonPath.read(odgovor, "$.id");   // id nove rezervacije iz JSON odgovora

        // isti termin ponovo: 409
        mvc.perform(post("/api/rezervacije").contentType(MediaType.APPLICATION_JSON).content(zahtev))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Vozilo je vec rezervisano u tom terminu"));

        // vracanje sa 25.000 km: od servisa (0 km) je predjeno vise od 14.000 km
        mvc.perform(post("/api/rezervacije/" + rezervacijaId + "/vracanje")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"kilometraza\": 25000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ZAVRSENA"))
                .andExpect(jsonPath("$.kmPriVracanju").value(25000));

        // u bazi: vozilo je na servisu i postoji otvoren servis
        Vozilo posle = voziloRepository.findById(v.getId()).orElseThrow();
        assertThat(posle.getStatus()).isEqualTo(StatusVozila.NA_SERVISU);
        assertThat(posle.getKilometraza()).isEqualTo(25000);
        assertThat(servisRepository.findByVozilo_IdAndZavrsetakIsNull(v.getId())).isPresent();

        // vozilo na servisu ne moze da se rezervise
        mvc.perform(post("/api/rezervacije").contentType(MediaType.APPLICATION_JSON)
                        .content(json(v.getId(), k.getId(), POCETAK.plusDays(10), KRAJ.plusDays(10))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Vozilo je na servisu i ne moze da se rezervise"));
    }

    // 2. konkurentnost: 10 korisnika istovremeno rezervise isto vozilo za isti termin
    // ovde NEMA @Transactional, jer svaka rezervacija mora stvarno da se upise (commit),
    // inace niti ne bi videle jedna drugu; zato se podaci na kraju brisu rucno (finally)
    @Test
    void odIstovremenihRezervacijaProlaziTacnoJedna() throws Exception {
        int brojZahteva = 10;
        Vozilo v = voziloRepository.save(novoVozilo("IT-309-KONK"));
        List<Korisnik> korisnici = new ArrayList<>();
        for (int i = 1; i <= brojZahteva; i++) {
            korisnici.add(korisnikRepository.save(noviKorisnik("it309_konk_" + i)));
        }

        try {
            AtomicInteger uspesno = new AtomicInteger();
            AtomicInteger odbijeno = new AtomicInteger();
            CountDownLatch start = new CountDownLatch(1);   // sve niti krecu u istom trenutku
            ExecutorService pool = Executors.newFixedThreadPool(brojZahteva);

            List<Future<?>> zadaci = new ArrayList<>();
            for (Korisnik k : korisnici) {
                zadaci.add(pool.submit(() -> {
                    start.await();
                    try {
                        service.create(new CreateRezervacijaRequest(v.getId(), k.getId(), POCETAK, KRAJ));
                        uspesno.incrementAndGet();
                    } catch (BusinessException | ConcurrencyFailureException e) {
                        odbijeno.incrementAndGet();   // ono sto bi kroz HTTP bilo 409
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> z : zadaci) {
                z.get();   // ceka da se svi zahtevi zavrse
            }
            pool.shutdown();

            assertThat(uspesno.get()).isEqualTo(1);
            assertThat(odbijeno.get()).isEqualTo(brojZahteva - 1);
            assertThat(rezervacijaRepository.countPreklapanja(v.getId(), StatusRezervacije.AKTIVNA, POCETAK, KRAJ))
                    .isEqualTo(1);
        } finally {
            // brisanje test podataka: prvo rezervacije, pa korisnici, pa vozilo (zbog stranih kljuceva)
            List<Rezervacija> upisane = rezervacijaRepository.findAll(RezervacijaSpecs.zaVozilo(v.getId()));
            rezervacijaRepository.deleteAll(upisane);
            for (Korisnik k : korisnici) {
                korisnikRepository.deleteById(k.getId());
            }
            voziloRepository.deleteById(v.getId());
        }
    }

    // pom

    private static Vozilo novoVozilo(String registracija) {
        Vozilo v = new Vozilo();
        v.setRegistracija(registracija);
        v.setMarka("Test");
        v.setModel("Integracioni");
        v.setGodinaProizvodnje(2024);
        v.setKategorija(Kategorija.PUTNICKO);
        v.setStatus(StatusVozila.DOSTUPNO);
        v.setKilometraza(10000);
        v.setKmPoslednjegServisa(0);
        return v;
    }

    private static Korisnik noviKorisnik(String korisnickoIme) {
        Korisnik k = new Korisnik();
        k.setKorisnickoIme(korisnickoIme);
        k.setImePrezime("Test Korisnik");
        k.setEmail(korisnickoIme + "@test.rs");
        return k;
    }

    private static String json(int voziloId, int korisnikId, LocalDateTime pocetak, LocalDateTime kraj) {
        return "{\"voziloId\": " + voziloId + ", \"korisnikId\": " + korisnikId
                + ", \"pocetak\": \"" + pocetak + "\", \"kraj\": \"" + kraj + "\"}";
    }
}
