package rs.ac.fink.voznipark.service;

import rs.ac.fink.voznipark.config.PoslovnaPravila;
import rs.ac.fink.voznipark.dao.KorisnikDao;
import rs.ac.fink.voznipark.dao.RezervacijaDao;
import rs.ac.fink.voznipark.dao.ServisDao;
import rs.ac.fink.voznipark.dao.VoziloDao;
import rs.ac.fink.voznipark.db.ResourcesManager;
import rs.ac.fink.voznipark.dto.CreateRezervacijaRequest;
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

// poslovna logika za rezervacije
// isti obrazac transakcije kao u VoziloService
public class RezervacijaService {

    private final RezervacijaDao rezervacijaDao = new RezervacijaDao();
    private final VoziloDao voziloDao = new VoziloDao();
    private final KorisnikDao korisnikDao = new KorisnikDao();
    private final ServisDao servisDao = new ServisDao();

    public RezervacijaDto findById(int id) {
        try (Connection con = ResourcesManager.getConnection()) {
            con.setAutoCommit(false);
            con.setReadOnly(true);
            try {
                RezervacijaDto result = rezervacijaDao.findById(con, id)
                        .map(RezervacijaDto::from)
                        .orElseThrow(() -> new NotFoundException("Rezervacija", id));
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

    // rezervacija vozila za termin [pocetak, kraj)
    // VERZIJA BEZ ZASTITE: prvo proveri da li je termin slobodan, pa upisi
    // ako dva zahteva stignu u isto vreme, oba mogu da prodju proveru pre nego sto bilo koji upise,
    // pa nastaje dvostruka rezervacija; to ce pokazati klijent za opterecenje
    public RezervacijaDto create(CreateRezervacijaRequest req) {
        if (req == null) {
            throw new ValidationException("Telo zahteva je obavezno");
        }
        req.validate();

        try (Connection con = ResourcesManager.getConnection()) {
            con.setAutoCommit(false);
            try {
                // 1. vozilo postoji i moze da se rezervise
                Vozilo v = voziloDao.findById(con, req.voziloId())
                        .orElseThrow(() -> new NotFoundException("Vozilo", req.voziloId()));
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

                // 4. upis
                Rezervacija r = new Rezervacija();
                r.setVoziloId(req.voziloId());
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
                Rezervacija r = rezervacijaDao.findById(con, id)
                        .orElseThrow(() -> new NotFoundException("Rezervacija", id));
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
                Rezervacija r = rezervacijaDao.findById(con, id)
                        .orElseThrow(() -> new NotFoundException("Rezervacija", id));
                if (r.getStatus() != StatusRezervacije.AKTIVNA) {
                    throw new BusinessException("Moze da se vrati samo vozilo iz aktivne rezervacije, a ova je "
                            + r.getStatus());
                }

                // 2. nova kilometraza ne sme biti manja od trenutne
                Vozilo v = voziloDao.findById(con, r.getVoziloId())
                        .orElseThrow(() -> new NotFoundException("Vozilo", r.getVoziloId()));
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
}
