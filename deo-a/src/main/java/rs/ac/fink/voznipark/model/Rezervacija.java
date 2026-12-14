package rs.ac.fink.voznipark.model;

import java.time.LocalDateTime;

// red tabele rezervacija
// pravi ga RezervacijaDao iz ResultSet-a
public class Rezervacija {

    private int id;
    private int voziloId;
    private String registracija;   // nije kolona tabele rezervacija, dolazi iz JOIN-a sa tabelom vozilo
    private int korisnikId;
    private LocalDateTime pocetak;
    private LocalDateTime kraj;
    private StatusRezervacije status;
    private Integer kmPriVracanju;   // Integer, a ne int, jer je u bazi NULL dok se vozilo ne vrati
    private LocalDateTime kreirana;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getVoziloId() { return voziloId; }
    public void setVoziloId(int voziloId) { this.voziloId = voziloId; }

    public String getRegistracija() { return registracija; }
    public void setRegistracija(String registracija) { this.registracija = registracija; }

    public int getKorisnikId() { return korisnikId; }
    public void setKorisnikId(int korisnikId) { this.korisnikId = korisnikId; }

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
