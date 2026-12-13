package rs.ac.fink.voznipark.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

// tabela vozilo
@Entity
@Table(name = "vozilo")
public class Vozilo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "vozilo_id")
    private Integer id;

    @Column(nullable = false, length = 20)
    private String registracija;

    @Column(nullable = false, length = 50)
    private String marka;

    @Column(nullable = false, length = 50)
    private String model;

    @Column(name = "godina_proizvodnje", nullable = false)
    private Integer godinaProizvodnje;

    // enum se cuva kao tekst ("KOMBI")
    // @JdbcTypeCode(VARCHAR): Hibernate na MySQL-u za enum ocekuje kolonu tipa ENUM,
    // a u nasoj semi je VARCHAR
    // bez ovoga ddl-auto=validate odbija pokretanje
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Kategorija kategorija;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private StatusVozila status;

    @Column(nullable = false)
    private Integer kilometraza;

    @Column(name = "km_poslednjeg_servisa", nullable = false)
    private Integer kmPoslednjegServisa;

    // optimisticko zakljucavanje: Hibernate pri svakom UPDATE-u vozila dodaje "AND version = ?"
    // i povecava verziju
    // u delu A smo to pisali rucno u VoziloDao.povecajVerziju
    @Version
    @Column(nullable = false)
    private Integer version;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getRegistracija() { return registracija; }
    public void setRegistracija(String registracija) { this.registracija = registracija; }

    public String getMarka() { return marka; }
    public void setMarka(String marka) { this.marka = marka; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public Integer getGodinaProizvodnje() { return godinaProizvodnje; }
    public void setGodinaProizvodnje(Integer godinaProizvodnje) { this.godinaProizvodnje = godinaProizvodnje; }

    public Kategorija getKategorija() { return kategorija; }
    public void setKategorija(Kategorija kategorija) { this.kategorija = kategorija; }

    public StatusVozila getStatus() { return status; }
    public void setStatus(StatusVozila status) { this.status = status; }

    public Integer getKilometraza() { return kilometraza; }
    public void setKilometraza(Integer kilometraza) { this.kilometraza = kilometraza; }

    public Integer getKmPoslednjegServisa() { return kmPoslednjegServisa; }
    public void setKmPoslednjegServisa(Integer kmPoslednjegServisa) { this.kmPoslednjegServisa = kmPoslednjegServisa; }

    // verziju menja samo Hibernate, zato nema settera
    public Integer getVersion() { return version; }
}
