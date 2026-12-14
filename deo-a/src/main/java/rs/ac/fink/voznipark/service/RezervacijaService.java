package rs.ac.fink.voznipark.service;

import rs.ac.fink.voznipark.config.Config;
import rs.ac.fink.voznipark.config.PoslovnaPravila;
import rs.ac.fink.voznipark.dao.KorisnikDao;
import rs.ac.fink.voznipark.dao.RezervacijaDao;
import rs.ac.fink.voznipark.dao.ServisDao;
import rs.ac.fink.voznipark.dao.VoziloDao;
import rs.ac.fink.voznipark.db.ResourcesManager;
import rs.ac.fink.voznipark.dto.CreateRezervacijaRequest;
import rs.ac.fink.voznipark.dto.PageDto;
import rs.ac.fink.voznipark.dto.RezervacijaDto;
import rs.ac.fink.voznipark.dto.VracanjeRequest;
import rs.ac.fink.voznipark.exception.BusinessException;
import rs.ac.fink.voznipark.exception.DataAccessException;
import rs.ac.fink.voznipark.exception.NotFoundException;
import rs.ac.fink.voznipark.exception.ValidationException;
import rs.ac.fink.voznipark.model.Rezervacija;
import rs.ac.fink.voznipark.model.StatusRezervacije;
import rs.ac.fink.voznipark.model.StatusVozila;
import rs.ac.fink.voznipark.model.Vozilo;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// poslovna logika za rezervacije
// isti obrazac transakcije kao u VoziloService
public class RezervacijaService {

    // koja zastita od istovremenih zahteva se koristi: BEZ_ZASTITE, PESIMISTICKA ili OPTIMISTICKA
    // bira se u app.properties (rezervacija.zastita), da bi se ista operacija testirala u sve tri verzije
    private static final String ZASTITA = Config.get("rezervacija.zastita");

    private final RezervacijaDao rezervacijaDao = new RezervacijaDao();
    private final VoziloDao voziloDao = new VoziloDao();
    private final KorisnikDao korisnikDao = new KorisnikDao();
    private final ServisDao servisDao = new ServisDao();

    public RezervacijaDto findById(int id) {
        try (Connection con = ResourcesManager.getConnection()) {
            con.setAutoCommit(false);
            con.setReadOnly(true);
            try {
                Rezervacija nadjen = rezervacijaDao.findById(con, id);
                if (nadjen == null) {
                    throw new NotFoundException("Rezervacija", id);
                }
                RezervacijaDto result = RezervacijaDto.from(nadjen);
                con.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    // lista rezervacija sa filterom po vozilu i statusu i stranicenjem
    public PageDto<RezervacijaDto> findAll(String voziloId, String status, int page, int size) {
        Integer v = parseVoziloId(voziloId);
        StatusRezervacije s = parseStatus(status);
        if (page < 0) {
            throw new ValidationException("page ne sme biti negativan");
        }
        if (size < 1 || size > 100) {
            throw new ValidationException("size mora biti izmedju 1 i 100");
        }

        try (Connection con = ResourcesManager.getConnection()) {
            con.setAutoCommit(false);
            con.setReadOnly(true);
            try {
                List<RezervacijaDto> content = new ArrayList<>();
                for (Rezervacija jedan : rezervacijaDao.findAll(con, v, s, size, page * size)) {
                    content.add(RezervacijaDto.from(jedan));   // model -> DTO
                }
                long total = rezervacijaDao.count(con, v, s);
                con.commit();
                return PageDto.of(content, page, size, total);
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    // rezervacija vozila za termin [pocetak, kraj)
    // obrazac je: proveri da li je termin slobodan, pa upisi
    //  - BEZ_ZASTITE: ako dva zahteva stignu u isto vreme, oba prodju proveru pre nego sto bilo koji
    //    upise, pa nastaje dvostruka rezervacija (to je pokazao klijent za opterecenje)
    //  - PESIMISTICKA: red vozila se zakljuca (FOR UPDATE) na pocetku, pa zahtevi za isto vozilo
    //    idu jedan po jedan; svaki sledeci vidi rezervaciju prethodnog i dobije 409
    //  - OPTIMISTICKA: nista se ne zakljucava unapred; na kraju se poveca verzija vozila, i ako je
    //    neko drugi stigao pre nas (verzija vise nije ista), dobijamo 409
    public RezervacijaDto create(CreateRezervacijaRequest req) {
        if (req == null) {
            throw new ValidationException("Telo zahteva je obavezno");
        }
        req.validate();

        try (Connection con = ResourcesManager.getConnection()) {
            con.setAutoCommit(false);
            try {
                // 1. vozilo postoji i moze da se rezervise
                Vozilo v;
                if (ZASTITA.equals("PESIMISTICKA")) {
                    // mora biti PRVI upit u transakciji
                    v = voziloDao.findByIdForUpdate(con, req.voziloId());
                } else {
                    v = voziloDao.findById(con, req.voziloId());
                }
                if (v == null) {
                    throw new NotFoundException("Vozilo", req.voziloId());
                }
                if (v.getStatus() == StatusVozila.NA_SERVISU) {
                    throw new BusinessException("Vozilo je na servisu i ne moze da se rezervise");
                }
                if (v.getStatus() == StatusVozila.OTPISANO) {
                    throw new BusinessException("Vozilo je otpisano i ne moze da se rezervise");
                }

                // 2. korisnik postoji i nema vec 2 aktivne rezervacije
                if (!korisnikDao.exists(con, req.korisnikId())) {
                    throw new NotFoundException("Korisnik", req.korisnikId());
                }
                if (rezervacijaDao.countAktivneZaKorisnika(con, req.korisnikId())
                        >= PoslovnaPravila.MAX_AKTIVNIH_REZERVACIJA) {
                    throw new BusinessException("Korisnik vec ima "
                            + PoslovnaPravila.MAX_AKTIVNIH_REZERVACIJA + " aktivne rezervacije");
                }

                // 3. termin je slobodan (ovo je provera na kojoj se testira konkurentnost)
                if (rezervacijaDao.postojiPreklapanje(con, req.voziloId(), req.pocetak(), req.kraj())) {
                    throw new BusinessException("Vozilo je vec rezervisano u tom terminu");
                }

                // 3b. optimisticka zastita: verzija vozila mora biti ista kao kad smo ga procitali
                if (ZASTITA.equals("OPTIMISTICKA")) {
                    boolean uspelo = voziloDao.povecajVerziju(con, v.getId(), v.getVersion());
                    if (!uspelo) {
                        throw new BusinessException("Vozilo je u medjuvremenu rezervisao neko drugi, pokusajte ponovo");
                    }
                }

                // 4. upis
                Rezervacija r = new Rezervacija();
                r.setVoziloId(req.voziloId());
                r.setRegistracija(v.getRegistracija());   // vozilo je vec ucitano u koraku 1
                r.setKorisnikId(req.korisnikId());
                r.setPocetak(req.pocetak());
                r.setKraj(req.kraj());
                r.setStatus(StatusRezervacije.AKTIVNA);
                r.setKreirana(LocalDateTime.now().withNano(0));
                r.setId(rezervacijaDao.insert(con, r));

                con.commit();
                return RezervacijaDto.from(r);
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    // otkazivanje rezervacije
    // moze samo AKTIVNA rezervacija koja jos nije pocela
    public RezervacijaDto otkazi(int id) {
        try (Connection con = ResourcesManager.getConnection()) {
            con.setAutoCommit(false);
            try {
                Rezervacija r = rezervacijaDao.findById(con, id);
                if (r == null) {
                    throw new NotFoundException("Rezervacija", id);
                }
                if (r.getStatus() != StatusRezervacije.AKTIVNA) {
                    throw new BusinessException("Moze da se otkaze samo aktivna rezervacija, a ova je "
                            + r.getStatus());
                }
                if (!r.getPocetak().isAfter(LocalDateTime.now())) {
                    throw new BusinessException("Rezervacija je vec pocela i ne moze da se otkaze");
                }

                rezervacijaDao.updateStatus(con, id, StatusRezervacije.OTKAZANA);
                r.setStatus(StatusRezervacije.OTKAZANA);

                con.commit();
                return RezervacijaDto.from(r);
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    // vracanje vozila sa upisom kilometraze
    // ako je od poslednjeg servisa predjeno 14.000 km ili vise, vozilo automatski ide na servis
    // sve (rezervacija, vozilo, servis) je u jednoj transakciji: ili se upise sve, ili nista
    public RezervacijaDto vrati(int id, VracanjeRequest req) {
        if (req == null) {
            throw new ValidationException("Telo zahteva je obavezno");
        }
        req.validate();

        try (Connection con = ResourcesManager.getConnection()) {
            con.setAutoCommit(false);
            try {
                // 1. rezervacija postoji i aktivna je
                Rezervacija r = rezervacijaDao.findById(con, id);
                if (r == null) {
                    throw new NotFoundException("Rezervacija", id);
                }
                if (r.getStatus() != StatusRezervacije.AKTIVNA) {
                    throw new BusinessException("Moze da se vrati samo vozilo iz aktivne rezervacije, a ova je "
                            + r.getStatus());
                }

                // 2. nova kilometraza ne sme biti manja od trenutne
                Vozilo v = voziloDao.findById(con, r.getVoziloId());
                if (v == null) {
                    throw new NotFoundException("Vozilo", r.getVoziloId());
                }
                int novaKm = req.kilometraza();
                if (novaKm < v.getKilometraza()) {
                    throw new BusinessException("Kilometraza " + novaKm
                            + " je manja od trenutne (" + v.getKilometraza() + ")");
                }

                // 3. rezervacija je zavrsena, vozilo dobija novu kilometrazu
                rezervacijaDao.zavrsi(con, id, novaKm);
                voziloDao.updateKilometraza(con, v.getId(), novaKm);

                // 4. automatski servis kad se predje prag
                int predjenoOdServisa = novaKm - v.getKmPoslednjegServisa();
                if (predjenoOdServisa >= PoslovnaPravila.PRAG_SERVISA_KM) {
                    voziloDao.updateStatus(con, v.getId(), StatusVozila.NA_SERVISU);
                    servisDao.insert(con, v.getId(), novaKm, LocalDateTime.now().withNano(0),
                            "Automatski servis - predjeno " + predjenoOdServisa + " km od poslednjeg servisa");
                }

                r.setStatus(StatusRezervacije.ZAVRSENA);
                r.setKmPriVracanju(novaKm);

                con.commit();
                return RezervacijaDto.from(r);
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    // pom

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
