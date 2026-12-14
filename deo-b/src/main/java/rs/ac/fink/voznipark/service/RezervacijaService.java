package rs.ac.fink.voznipark.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.ac.fink.voznipark.config.PoslovnaPravila;
import rs.ac.fink.voznipark.dto.CreateRezervacijaRequest;
import rs.ac.fink.voznipark.dto.PageDto;
import rs.ac.fink.voznipark.dto.RezervacijaDto;
import rs.ac.fink.voznipark.dto.VracanjeRequest;
import rs.ac.fink.voznipark.entity.Korisnik;
import rs.ac.fink.voznipark.entity.Rezervacija;
import rs.ac.fink.voznipark.entity.Servis;
import rs.ac.fink.voznipark.entity.StatusRezervacije;
import rs.ac.fink.voznipark.entity.StatusVozila;
import rs.ac.fink.voznipark.entity.Vozilo;
import rs.ac.fink.voznipark.exception.BusinessException;
import rs.ac.fink.voznipark.exception.NotFoundException;
import rs.ac.fink.voznipark.exception.ValidationException;
import rs.ac.fink.voznipark.repository.KorisnikRepository;
import rs.ac.fink.voznipark.repository.RezervacijaRepository;
import rs.ac.fink.voznipark.repository.RezervacijaSpecs;
import rs.ac.fink.voznipark.repository.ServisRepository;
import rs.ac.fink.voznipark.repository.VoziloRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// poslovna logika za rezervacije (ista pravila i isti redosled provera kao u delu A)
@Service
public class RezervacijaService {

    private static final int MAX_SIZE = 100;

    // koja zastita od istovremenih zahteva se koristi: PESIMISTICKA ili OPTIMISTICKA
    // bira se u application.yml (rezervacija.zastita), kao u delu A u app.properties
    // @Value: Spring upisuje vrednost iz application.yml u ovo polje
    @Value("${rezervacija.zastita}")
    private String zastita;

    private final RezervacijaRepository rezervacijaRepository;
    private final VoziloRepository voziloRepository;
    private final KorisnikRepository korisnikRepository;
    private final ServisRepository servisRepository;

    public RezervacijaService(RezervacijaRepository rezervacijaRepository, VoziloRepository voziloRepository,
                              KorisnikRepository korisnikRepository, ServisRepository servisRepository) {
        this.rezervacijaRepository = rezervacijaRepository;
        this.voziloRepository = voziloRepository;
        this.korisnikRepository = korisnikRepository;
        this.servisRepository = servisRepository;
    }

    // citanje

    @Transactional(readOnly = true)
    public RezervacijaDto findById(int id) {
        return RezervacijaDto.from(nadjiRezervaciju(id));
    }

    // lista sa filterom po vozilu i statusu i stranicenjem
    @Transactional(readOnly = true)
    public PageDto<RezervacijaDto> findAll(String voziloId, String status, int page, int size) {
        Integer v = parseVoziloId(voziloId);
        StatusRezervacije s = parseStatus(status);
        if (page < 0) {
            throw new ValidationException("page ne sme biti negativan");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new ValidationException("size mora biti izmedju 1 i " + MAX_SIZE);
        }

        Specification<Rezervacija> filter = Specification.where(RezervacijaSpecs.zaVozilo(v))
                .and(RezervacijaSpecs.imaStatus(s));
        Pageable stranica = PageRequest.of(page, size, Sort.by("id"));
        Page<Rezervacija> rezultat = rezervacijaRepository.findAll(filter, stranica);

        List<RezervacijaDto> content = new ArrayList<>();
        for (Rezervacija r : rezultat.getContent()) {
            content.add(RezervacijaDto.from(r));   // entitet -> DTO
        }
        return new PageDto<>(content, page, size, rezultat.getTotalElements(), rezultat.getTotalPages());
    }

    // izmene

    // rezervacija vozila za termin [pocetak, kraj)
    // obrazac je isti kao u delu A: proveri da li je termin slobodan, pa upisi
    //  - PESIMISTICKA: red vozila se zakljuca (FOR UPDATE) na pocetku, pa zahtevi za isto vozilo
    //    idu jedan po jedan; svaki sledeci vidi rezervaciju prethodnog i dobije 409
    //  - OPTIMISTICKA: nista se ne zakljucava
    //    na kraju transakcije se poveca verzija vozila,
    //    i ako je neko drugi stigao pre nas, transakcija se ponistava i dobijamo 409
    @Transactional
    public RezervacijaDto create(CreateRezervacijaRequest req) {
        // 0. termin (polja su sigurno popunjena, to je proverio @Valid u kontroleru)
        proveriTermin(req.pocetak(), req.kraj());

        // 1. vozilo postoji i moze da se rezervise
        //    kod pesimisticke ovo mora biti PRVI upit u transakciji
        Vozilo v = nadjiVoziloZaRezervaciju(req.voziloId());
        if (v.getStatus() == StatusVozila.NA_SERVISU) {
            throw new BusinessException("Vozilo je na servisu i ne moze da se rezervise");
        }
        if (v.getStatus() == StatusVozila.OTPISANO) {
            throw new BusinessException("Vozilo je otpisano i ne moze da se rezervise");
        }

        // 2. korisnik postoji i nema vec 2 aktivne rezervacije
        Optional<Korisnik> korisnik = korisnikRepository.findById(req.korisnikId());
        if (korisnik.isEmpty()) {
            throw new NotFoundException("Korisnik", req.korisnikId());
        }
        if (rezervacijaRepository.countByKorisnik_IdAndStatus(req.korisnikId(), StatusRezervacije.AKTIVNA)
                >= PoslovnaPravila.MAX_AKTIVNIH_REZERVACIJA) {
            throw new BusinessException("Korisnik vec ima "
                    + PoslovnaPravila.MAX_AKTIVNIH_REZERVACIJA + " aktivne rezervacije");
        }

        // 3. termin je slobodan
        if (rezervacijaRepository.countPreklapanja(v.getId(), StatusRezervacije.AKTIVNA,
                req.pocetak(), req.kraj()) > 0) {
            throw new BusinessException("Vozilo je vec rezervisano u tom terminu");
        }

        // 4. upis
        Rezervacija r = new Rezervacija();
        r.setVozilo(v);
        r.setKorisnik(korisnik.get());
        r.setPocetak(req.pocetak());
        r.setKraj(req.kraj());
        r.setStatus(StatusRezervacije.AKTIVNA);
        r.setKreirana(LocalDateTime.now().withNano(0));
        Rezervacija sacuvana = rezervacijaRepository.save(r);
        return RezervacijaDto.from(sacuvana);
    }

    // otkazivanje: moze samo AKTIVNA rezervacija koja jos nije pocela
    @Transactional
    public RezervacijaDto otkazi(int id) {
        Rezervacija r = nadjiRezervaciju(id);
        if (r.getStatus() != StatusRezervacije.AKTIVNA) {
            throw new BusinessException("Moze da se otkaze samo aktivna rezervacija, a ova je " + r.getStatus());
        }
        if (!r.getPocetak().isAfter(LocalDateTime.now())) {
            throw new BusinessException("Rezervacija je vec pocela i ne moze da se otkaze");
        }

        r.setStatus(StatusRezervacije.OTKAZANA);
        return RezervacijaDto.from(r);
    }

    // vracanje vozila sa upisom kilometraze
    // ako je od poslednjeg servisa predjeno 14.000 km ili vise, vozilo automatski ide na servis
    // sve je u jednoj transakciji (@Transactional): ili se upise sve, ili nista
    @Transactional
    public RezervacijaDto vrati(int id, VracanjeRequest req) {
        // 1. rezervacija postoji i aktivna je
        Rezervacija r = nadjiRezervaciju(id);
        if (r.getStatus() != StatusRezervacije.AKTIVNA) {
            throw new BusinessException("Moze da se vrati samo vozilo iz aktivne rezervacije, a ova je "
                    + r.getStatus());
        }

        // 2. nova kilometraza ne sme biti manja od trenutne
        Vozilo v = r.getVozilo();
        int novaKm = req.kilometraza();
        if (novaKm < v.getKilometraza()) {
            throw new BusinessException("Kilometraza " + novaKm
                    + " je manja od trenutne (" + v.getKilometraza() + ")");
        }

        // 3. rezervacija je zavrsena, vozilo dobija novu kilometrazu
        r.setStatus(StatusRezervacije.ZAVRSENA);
        r.setKmPriVracanju(novaKm);
        v.setKilometraza(novaKm);

        // 4. automatski servis kad se predje prag
        int predjenoOdServisa = novaKm - v.getKmPoslednjegServisa();
        if (predjenoOdServisa >= PoslovnaPravila.PRAG_SERVISA_KM) {
            v.setStatus(StatusVozila.NA_SERVISU);

            Servis s = new Servis();
            s.setVozilo(v);
            s.setKilometraza(novaKm);
            s.setPocetak(LocalDateTime.now().withNano(0));
            s.setOpis("Automatski servis - predjeno " + predjenoOdServisa + " km od poslednjeg servisa");
            servisRepository.save(s);
        }
        // izmene rezervacije i vozila Hibernate upisuje sam na kraju transakcije
        return RezervacijaDto.from(r);
    }

    // pom

    private Rezervacija nadjiRezervaciju(int id) {
        Optional<Rezervacija> nadjena = rezervacijaRepository.findById(id);
        if (nadjena.isEmpty()) {
            throw new NotFoundException("Rezervacija", id);
        }
        return nadjena.get();
    }

    // ucitava vozilo sa izabranom zastitom, ili baca 404
    private Vozilo nadjiVoziloZaRezervaciju(int id) {
        Optional<Vozilo> nadjeno;
        if (zastita.equals("PESIMISTICKA")) {
            nadjeno = voziloRepository.findByIdPesimisticki(id);
        } else if (zastita.equals("OPTIMISTICKA")) {
            nadjeno = voziloRepository.findByIdOptimisticki(id);
        } else {
            throw new IllegalStateException("Nepoznata vrednost za rezervacija.zastita: " + zastita);
        }
        if (nadjeno.isEmpty()) {
            throw new NotFoundException("Vozilo", id);
        }
        return nadjeno.get();
    }

    // iste provere termina kao u delu A (CreateRezervacijaRequest.validate)
    private static void proveriTermin(LocalDateTime pocetak, LocalDateTime kraj) {
        if (!pocetak.isBefore(kraj)) {
            throw new ValidationException("Pocetak mora biti pre kraja");
        }
        if (pocetak.isBefore(LocalDateTime.now())) {
            throw new ValidationException("Pocetak ne sme biti u proslosti");
        }
        if (kraj.isAfter(pocetak.plusDays(PoslovnaPravila.NAJDUZI_TERMIN_DANA))) {
            throw new ValidationException("Termin moze trajati najvise "
                    + PoslovnaPravila.NAJDUZI_TERMIN_DANA + " dana");
        }
    }

    // tekst iz ?voziloId= -> broj; prazno znaci "bez filtera" (null), tekst koji nije broj je 400
    private static Integer parseVoziloId(String vrednost) {
        if (vrednost == null || vrednost.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(vrednost.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("voziloId mora biti broj: " + vrednost);
        }
    }

    // tekst iz ?status= -> StatusRezervacije; prazno znaci "bez filtera" (null), nepostojeca vrednost je 400
    private static StatusRezervacije parseStatus(String vrednost) {
        if (vrednost == null || vrednost.isBlank()) {
            return null;
        }
        try {
            return StatusRezervacije.valueOf(vrednost.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Nepoznata vrednost za status: " + vrednost);
        }
    }
}
