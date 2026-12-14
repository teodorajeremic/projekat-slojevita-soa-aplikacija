package rs.ac.fink.voznipark.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.ac.fink.voznipark.config.PoslovnaPravila;
import rs.ac.fink.voznipark.dto.CreateVoziloRequest;
import rs.ac.fink.voznipark.dto.PageDto;
import rs.ac.fink.voznipark.dto.UpdateVoziloRequest;
import rs.ac.fink.voznipark.dto.VoziloDto;
import rs.ac.fink.voznipark.entity.Kategorija;
import rs.ac.fink.voznipark.entity.Servis;
import rs.ac.fink.voznipark.entity.StatusRezervacije;
import rs.ac.fink.voznipark.entity.StatusVozila;
import rs.ac.fink.voznipark.entity.Vozilo;
import rs.ac.fink.voznipark.exception.BusinessException;
import rs.ac.fink.voznipark.exception.NotFoundException;
import rs.ac.fink.voznipark.exception.ValidationException;
import rs.ac.fink.voznipark.repository.RezervacijaRepository;
import rs.ac.fink.voznipark.repository.ServisRepository;
import rs.ac.fink.voznipark.repository.VoziloRepository;
import rs.ac.fink.voznipark.repository.VoziloSpecs;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// poslovna logika za vozila (ista pravila kao u delu A)
//
// @Transactional - u delu A smo pisali rucno u svakoj metodi
@Service
public class VoziloService {

    private static final int MAX_SIZE = 100;

    private final VoziloRepository voziloRepository;
    private final RezervacijaRepository rezervacijaRepository;
    private final ServisRepository servisRepository;

    // Spring sam prosledjuje repozitorijume
    // u delu A smo pisali new VoziloDao()
    public VoziloService(VoziloRepository voziloRepository, RezervacijaRepository rezervacijaRepository,
                         ServisRepository servisRepository) {
        this.voziloRepository = voziloRepository;
        this.rezervacijaRepository = rezervacijaRepository;
        this.servisRepository = servisRepository;
    }

    // citanje

    @Transactional(readOnly = true)
    public VoziloDto findById(int id) {
        return VoziloDto.from(nadjiVozilo(id));
    }

    // lista sa filterom po statusu i kategoriji i stranicenjem
    @Transactional(readOnly = true)
    public PageDto<VoziloDto> findAll(String status, String kategorija, int page, int size) {
        StatusVozila s = parseStatus(status);
        Kategorija k = parseKategorija(kategorija);
        if (page < 0) {
            throw new ValidationException("page ne sme biti negativan");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new ValidationException("size mora biti izmedju 1 i " + MAX_SIZE);
        }

        // WHERE iz filtera + stranica sortirana po id
        Specification<Vozilo> filter = Specification.where(VoziloSpecs.imaStatus(s)).and(VoziloSpecs.imaKategoriju(k));
        Pageable stranica = PageRequest.of(page, size, Sort.by("id"));
        Page<Vozilo> rezultat = voziloRepository.findAll(filter, stranica);

        List<VoziloDto> content = new ArrayList<>();
        for (Vozilo v : rezultat.getContent()) {
            content.add(VoziloDto.from(v));   // entitet -> DTO
        }
        return new PageDto<>(content, page, size, rezultat.getTotalElements(), rezultat.getTotalPages());
    }

    // izmene

    // dodaje vozilo, ako ima mesta u voznom parku i registracija nije zauzeta
    @Transactional
    public VoziloDto create(CreateVoziloRequest req) {
        if (voziloRepository.countByStatusNot(StatusVozila.OTPISANO) >= PoslovnaPravila.KAPACITET_VOZNOG_PARKA) {
            throw new BusinessException("Vozni park je pun: najvise "
                    + PoslovnaPravila.KAPACITET_VOZNOG_PARKA + " vozila");
        }
        if (voziloRepository.existsByRegistracija(req.registracija())) {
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

        Vozilo sacuvano = voziloRepository.save(v);    // INSERT, baza dodeli id
        return VoziloDto.from(sacuvano);
    }

    // menja opisne podatke vozila (ne kilometrazu i status)
    @Transactional
    public VoziloDto update(int id, UpdateVoziloRequest req) {
        Vozilo v = nadjiVozilo(id);
        if (v.getStatus() == StatusVozila.OTPISANO) {
            throw new BusinessException("Otpisano vozilo ne moze da se menja");
        }
        if (voziloRepository.existsByRegistracijaAndIdNot(req.registracija(), id)) {
            throw new BusinessException("Vozilo sa registracijom " + req.registracija() + " vec postoji");
        }

        v.setRegistracija(req.registracija());
        v.setMarka(req.marka());
        v.setModel(req.model());
        v.setGodinaProizvodnje(req.godinaProizvodnje());
        v.setKategorija(req.kategorija());
        // nema poziva save(): vozilo je ucitano u ovoj transakciji, pa Hibernate sam primeti izmene
        return VoziloDto.from(v);
    }

    // brisanje = otpis (status OTPISANO), red ostaje u bazi
    @Transactional
    public void delete(int id) {
        Vozilo v = nadjiVozilo(id);
        if (v.getStatus() != StatusVozila.OTPISANO) {
            if (rezervacijaRepository.existsByVozilo_IdAndStatus(id, StatusRezervacije.AKTIVNA)) {
                throw new BusinessException("Vozilo ima aktivne rezervacije i ne moze da se otpise");
            }
            v.setStatus(StatusVozila.OTPISANO);   // UPDATE na kraju transakcije, kao gore
        }
    }

    // zavrsetak servisa: vozilo je ponovo DOSTUPNO, a brojanje km do sledeceg servisa krece ispocetka
    @Transactional
    public VoziloDto zavrsiServis(int id) {
        Vozilo v = nadjiVozilo(id);
        if (v.getStatus() != StatusVozila.NA_SERVISU) {
            throw new BusinessException("Vozilo nije na servisu");
        }

        v.setStatus(StatusVozila.DOSTUPNO);
        v.setKmPoslednjegServisa(v.getKilometraza());

        // zatvara servis koji je u toku (onaj kome je zavrsetak jos NULL)
        Optional<Servis> uToku = servisRepository.findByVozilo_IdAndZavrsetakIsNull(id);
        if (uToku.isPresent()) {
            uToku.get().setZavrsetak(LocalDateTime.now().withNano(0));
        }
        return VoziloDto.from(v);
    }

    // pom

    // ucitava vozilo ili baca 404
    private Vozilo nadjiVozilo(int id) {
        Optional<Vozilo> nadjeno = voziloRepository.findById(id);   // repozitorijum vraca Optional
        if (nadjeno.isEmpty()) {
            throw new NotFoundException("Vozilo", id);
        }
        return nadjeno.get();
    }

    // tekst iz ?status= -> StatusVozila; prazno znaci "bez filtera" (null), nepostojeca vrednost je 400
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
