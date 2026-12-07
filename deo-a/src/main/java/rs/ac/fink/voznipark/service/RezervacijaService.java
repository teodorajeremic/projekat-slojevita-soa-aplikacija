package rs.ac.fink.voznipark.service;

import rs.ac.fink.voznipark.config.PoslovnaPravila;
import rs.ac.fink.voznipark.dao.KorisnikDao;
import rs.ac.fink.voznipark.dao.RezervacijaDao;
import rs.ac.fink.voznipark.dao.VoziloDao;
import rs.ac.fink.voznipark.db.ResourcesManager;
import rs.ac.fink.voznipark.dto.CreateRezervacijaRequest;
import rs.ac.fink.voznipark.dto.RezervacijaDto;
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
}
