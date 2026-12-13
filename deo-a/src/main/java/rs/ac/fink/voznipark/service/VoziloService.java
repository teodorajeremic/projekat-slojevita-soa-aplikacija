package rs.ac.fink.voznipark.service;

import rs.ac.fink.voznipark.config.PoslovnaPravila;
import rs.ac.fink.voznipark.dao.ServisDao;
import rs.ac.fink.voznipark.dao.VoziloDao;
import rs.ac.fink.voznipark.db.ResourcesManager;
import rs.ac.fink.voznipark.dto.CreateVoziloRequest;
import rs.ac.fink.voznipark.dto.PageDto;
import rs.ac.fink.voznipark.dto.UpdateVoziloRequest;
import rs.ac.fink.voznipark.dto.VoziloDto;
import rs.ac.fink.voznipark.exception.BusinessException;
import rs.ac.fink.voznipark.exception.DataAccessException;
import rs.ac.fink.voznipark.exception.NotFoundException;
import rs.ac.fink.voznipark.exception.ValidationException;
import rs.ac.fink.voznipark.model.Kategorija;
import rs.ac.fink.voznipark.model.StatusVozila;
import rs.ac.fink.voznipark.model.Vozilo;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// poslovna logika za vozila
// ovde se otvara konekcija i upravlja transakcijom: jedna poslovna operacija = jedna konekcija = jedna transakcija
// u delu b ce isto raditi @Transactional

public class VoziloService {

    private static final int MAX_SIZE = 100;

    private final VoziloDao voziloDao = new VoziloDao();
    private final ServisDao servisDao = new ServisDao();

    // citnje

    public VoziloDto findById(int id) {
        try (Connection con = ResourcesManager.getConnection()) {
            con.setAutoCommit(false); // pocetak transakcije
            con.setReadOnly(true);
            try {
                Vozilo nadjen = voziloDao.findById(con, id);
                if (nadjen == null) {
                    throw new NotFoundException("Vozilo", id);
                }
                VoziloDto result = VoziloDto.from(nadjen);
                con.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                con.rollback();// svaka greska ponistava transakciju
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    // lista sa filterom po statusu i kategoriji i stranicenjem
    public PageDto<VoziloDto> findAll(String status, String kategorija, int page, int size) {
        StatusVozila s = parseStatus(status);
        Kategorija k = parseKategorija(kategorija);
        if (page < 0) {
            throw new ValidationException("page ne sme biti negativan");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new ValidationException("size mora biti izmedju 1 i " + MAX_SIZE);
        }

        try (Connection con = ResourcesManager.getConnection()) {
            con.setAutoCommit(false);
            con.setReadOnly(true);
            try {
                List<VoziloDto> content = new ArrayList<>();
                for (Vozilo jedan : voziloDao.findAll(con, s, k, size, page * size)) {
                    content.add(VoziloDto.from(jedan));   // model -> DTO
                }
                long total = voziloDao.count(con, s, k);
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

    // izmene

    // dodaje vozilo, ako ima mesta u voznom parku i registracija nije zauzeta
    public VoziloDto create(CreateVoziloRequest req) {
        if (req == null) {
            throw new ValidationException("Telo zahteva je obavezno");
        }
        req.validate();

        try (Connection con = ResourcesManager.getConnection()) {
            con.setAutoCommit(false);
            try {
                if (voziloDao.countUVoznomParku(con) >= PoslovnaPravila.KAPACITET_VOZNOG_PARKA) {
                    throw new BusinessException("Vozni park je pun: najvise "
                            + PoslovnaPravila.KAPACITET_VOZNOG_PARKA + " vozila");
                }
                if (voziloDao.existsByRegistracija(con, req.registracija(), null)) {
                    throw new BusinessException("Vozilo sa registracijom " + req.registracija() + " vec postoji");
                }

                Vozilo v = new Vozilo();
                v.setRegistracija(req.registracija());
                v.setMarka(req.marka());
                v.setModel(req.model());
                v.setGodinaProizvodnje(req.godinaProizvodnje());
                v.setKategorija(req.kategorija());
                v.setStatus(StatusVozila.DOSTUPNO);
                v.setKilometraza(req.kilometraza());
                v.setKmPoslednjegServisa(req.kilometraza());   // novo vozilo se smatra servisiranim
                v.setId(voziloDao.insert(con, v));

                con.commit();
                return VoziloDto.from(v);
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    // menja opisne podatke vozila (ne kilometrazu i status)
    public VoziloDto update(int id, UpdateVoziloRequest req) {
        if (req == null) {
            throw new ValidationException("Telo zahteva je obavezno");
        }
        req.validate();

        try (Connection con = ResourcesManager.getConnection()) {
            con.setAutoCommit(false);
            try {
                Vozilo v = voziloDao.findById(con, id);
                if (v == null) {
                    throw new NotFoundException("Vozilo", id);
                }
                if (v.getStatus() == StatusVozila.OTPISANO) {
                    throw new BusinessException("Otpisano vozilo ne moze da se menja");
                }
                if (voziloDao.existsByRegistracija(con, req.registracija(), id)) {
                    throw new BusinessException("Vozilo sa registracijom " + req.registracija() + " vec postoji");
                }

                v.setRegistracija(req.registracija());
                v.setMarka(req.marka());
                v.setModel(req.model());
                v.setGodinaProizvodnje(req.godinaProizvodnje());
                v.setKategorija(req.kategorija());
                voziloDao.update(con, v);

                con.commit();
                return VoziloDto.from(v);
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    // brisanje = otpis (status OTPISANO)
    // red ostaje u bazi jer na njega pokazuju rezervacije i servisi (istorija)
    public void delete(int id) {
        try (Connection con = ResourcesManager.getConnection()) {
            con.setAutoCommit(false);
            try {
                Vozilo v = voziloDao.findById(con, id);
                if (v == null) {
                    throw new NotFoundException("Vozilo", id);
                }
                if (v.getStatus() != StatusVozila.OTPISANO) {
                    if (voziloDao.hasAktivneRezervacije(con, id)) {
                        throw new BusinessException("Vozilo ima aktivne rezervacije i ne moze da se otpise");
                    }
                    voziloDao.updateStatus(con, id, StatusVozila.OTPISANO);
                }
                con.commit();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    // zavrsetak servisa: vozilo je opet DOSTUPNO, a km poslednjeg servisa = trenutna kilometraza
    public VoziloDto zavrsiServis(int id) {
        try (Connection con = ResourcesManager.getConnection()) {
            con.setAutoCommit(false);
            try {
                Vozilo v = voziloDao.findById(con, id);
                if (v == null) {
                    throw new NotFoundException("Vozilo", id);
                }
                if (v.getStatus() != StatusVozila.NA_SERVISU) {
                    throw new BusinessException("Vozilo nije na servisu");
                }

                voziloDao.zavrsiServis(con, id);
                servisDao.zavrsi(con, id, LocalDateTime.now().withNano(0));
                v.setStatus(StatusVozila.DOSTUPNO);
                v.setKmPoslednjegServisa(v.getKilometraza());

                con.commit();
                return VoziloDto.from(v);
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    // pom

    // tekst iz ?status= -> StatusVozila
    // prazno znaci "bez filtera" (null)
    // nepostojeca vrednost je 400
    private static StatusVozila parseStatus(String vrednost) {
        if (vrednost == null || vrednost.isBlank()) {
            return null;
        }
        try {
            return StatusVozila.valueOf(vrednost.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Nepoznata vrednost za status: " + vrednost);
        }
    }

    // tekst iz ?kategorija= -> Kategorija
    private static Kategorija parseKategorija(String vrednost) {
        if (vrednost == null || vrednost.isBlank()) {
            return null;
        }
        try {
            return Kategorija.valueOf(vrednost.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Nepoznata vrednost za kategorija: " + vrednost);
        }
    }
}
