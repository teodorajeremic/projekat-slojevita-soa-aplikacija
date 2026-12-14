package rs.ac.fink.voznipark.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import rs.ac.fink.voznipark.entity.Kategorija;
import rs.ac.fink.voznipark.entity.StatusVozila;
import rs.ac.fink.voznipark.entity.Vozilo;

import static org.assertj.core.api.Assertions.assertThat;

// isto kao RezervacijaRepositoryTest: samo JPA sloj, nasa MySQL baza, rollback posle svakog testa
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class VoziloRepositoryTest {

    @Autowired
    VoziloRepository vozila;

    @Test
    void izvedeniUpitProveravaRegistracijuDrugogVozila() {
        Vozilo v = vozila.save(novoVozilo("TEST-309-A", Kategorija.KOMBI));

        assertThat(vozila.existsByRegistracija("TEST-309-A")).isTrue();
        // isto vozilo sme da zadrzi svoju registraciju pri izmeni
        assertThat(vozila.existsByRegistracijaAndIdNot("TEST-309-A", v.getId())).isFalse();
    }

    @Test
    void specificationKombinujeFiltere() {
        Vozilo dostupno = vozila.save(novoVozilo("TEST-309-D", Kategorija.TERETNO));
        Vozilo otpisan = vozila.save(novoVozilo("TEST-309-O", Kategorija.TERETNO));
        otpisan.setStatus(StatusVozila.OTPISANO);
        vozila.flush();

        // WHERE status = 'OTPISANO' AND kategorija = 'TERETNO'
        Specification<Vozilo> filter = Specification.where(VoziloSpecs.imaStatus(StatusVozila.OTPISANO))
                .and(VoziloSpecs.imaKategoriju(Kategorija.TERETNO));
        var stranica = vozila.findAll(filter, PageRequest.of(0, 100));

        assertThat(stranica.getContent()).extracting(Vozilo::getRegistracija)
                .contains("TEST-309-O")
                .doesNotContain(dostupno.getRegistracija());
    }

    // @Version: Hibernate sam povecava verziju pri svakoj izmeni vozila
    @Test
    void verzijaSePovecavaPriIzmeni() {
        Vozilo v = vozila.saveAndFlush(novoVozilo("TEST-309-V", Kategorija.PUTNICKO));
        Integer pre = v.getVersion();

        v.setMarka("Izmenjena marka");
        vozila.flush();   // UPDATE ... SET version = pre + 1 WHERE vozilo_id = ? AND version = pre

        assertThat(v.getVersion()).isEqualTo(pre + 1);
    }

    private Vozilo novoVozilo(String registracija, Kategorija kategorija) {
        Vozilo v = new Vozilo();
        v.setRegistracija(registracija);
        v.setMarka("Test");
        v.setModel("Test");
        v.setGodinaProizvodnje(2024);
        v.setKategorija(kategorija);
        v.setStatus(StatusVozila.DOSTUPNO);
        v.setKilometraza(1000);
        v.setKmPoslednjegServisa(0);
        return v;
    }
}
