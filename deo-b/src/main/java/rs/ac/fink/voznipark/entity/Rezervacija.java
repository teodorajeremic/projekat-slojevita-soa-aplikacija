package rs.ac.fink.voznipark.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

// tabela rezervacija
@Entity
@Table(name = "rezervacija")
public class Rezervacija {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "rezervacija_id")
    private Integer id;

    // umesto broja vozilo_id cuvamo ceo objekat Vozilo
    // Hibernate ga ucitava preko kolone vozilo_id
    // LAZY: vozilo se ucitava tek kad ga zatrazimo
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vozilo_id")
    private Vozilo vozilo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "korisnik_id")
    private Korisnik korisnik;

    @Column(nullable = false)
    private LocalDateTime pocetak;

    @Column(nullable = false)
    private LocalDateTime kraj;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)   // isto kao u Vozilo: kolona je VARCHAR, ne ENUM
    @Column(nullable = false, length = 20)
    private StatusRezervacije status;

    @Column(name = "km_pri_vracanju")   // moze biti NULL dok se vozilo ne vrati
    private Integer kmPriVracanju;

    @Column(nullable = false)
    private LocalDateTime kreirana;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Vozilo getVozilo() { return vozilo; }
    public void setVozilo(Vozilo vozilo) { this.vozilo = vozilo; }

    public Korisnik getKorisnik() { return korisnik; }
    public void setKorisnik(Korisnik korisnik) { this.korisnik = korisnik; }

    public LocalDateTime getPocetak() { return pocetak; }
    public void setPocetak(LocalDateTime pocetak) { this.pocetak = pocetak; }

    public LocalDateTime getKraj() { return kraj; }
    public void setKraj(LocalDateTime kraj) { this.kraj = kraj; }

    public StatusRezervacije getStatus() { return status; }
    public void setStatus(StatusRezervacije status) { this.status = status; }

    public Integer getKmPriVracanju() { return kmPriVracanju; }
    public void setKmPriVracanju(Integer kmPriVracanju) { this.kmPriVracanju = kmPriVracanju; }

    public LocalDateTime getKreirana() { return kreirana; }
    public void setKreirana(LocalDateTime kreirana) { this.kreirana = kreirana; }
}
