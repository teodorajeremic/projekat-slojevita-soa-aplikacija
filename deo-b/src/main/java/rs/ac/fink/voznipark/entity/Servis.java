package rs.ac.fink.voznipark.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

// tabela servis (istorija servisa)
@Entity
@Table(name = "servis")
public class Servis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "servis_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vozilo_id")
    private Vozilo vozilo;

    @Column(nullable = false)
    private Integer kilometraza;      // kilometraza pri slanju na servis

    @Column(nullable = false)
    private LocalDateTime pocetak;

    private LocalDateTime zavrsetak;  // NULL dok je vozilo na servisu

    @Column(nullable = false, length = 255)
    private String opis;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Vozilo getVozilo() { return vozilo; }
    public void setVozilo(Vozilo vozilo) { this.vozilo = vozilo; }

    public Integer getKilometraza() { return kilometraza; }
    public void setKilometraza(Integer kilometraza) { this.kilometraza = kilometraza; }

    public LocalDateTime getPocetak() { return pocetak; }
    public void setPocetak(LocalDateTime pocetak) { this.pocetak = pocetak; }

    public LocalDateTime getZavrsetak() { return zavrsetak; }
    public void setZavrsetak(LocalDateTime zavrsetak) { this.zavrsetak = zavrsetak; }

    public String getOpis() { return opis; }
    public void setOpis(String opis) { this.opis = opis; }
}
