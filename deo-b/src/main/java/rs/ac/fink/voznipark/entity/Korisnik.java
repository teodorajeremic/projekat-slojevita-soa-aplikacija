package rs.ac.fink.voznipark.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// tabela korisnik
// @Entity kaze Hibernate-u da je ovo red tabele
// on sam pravi SELECT/INSERT/UPDATE
// u delu A smo to pisali rucno u DAO klasama i u metodi map(ResultSet)
@Entity
@Table(name = "korisnik")
public class Korisnik {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // AUTO_INCREMENT u bazi
    @Column(name = "korisnik_id")
    private Integer id;

    @Column(name = "korisnicko_ime", nullable = false, length = 50)
    private String korisnickoIme;

    @Column(name = "ime_prezime", nullable = false, length = 100)
    private String imePrezime;

    @Column(nullable = false, length = 100)
    private String email;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getKorisnickoIme() { return korisnickoIme; }
    public void setKorisnickoIme(String korisnickoIme) { this.korisnickoIme = korisnickoIme; }

    public String getImePrezime() { return imePrezime; }
    public void setImePrezime(String imePrezime) { this.imePrezime = imePrezime; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}
