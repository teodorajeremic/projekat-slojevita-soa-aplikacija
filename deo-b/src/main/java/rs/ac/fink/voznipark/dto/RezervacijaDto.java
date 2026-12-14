package rs.ac.fink.voznipark.dto;

import rs.ac.fink.voznipark.entity.Rezervacija;
import rs.ac.fink.voznipark.entity.StatusRezervacije;

import java.time.LocalDateTime;

// rezervacija kako je vidi klijent, isti JSON kao u delu A
public record RezervacijaDto(int id, int voziloId, String registracija, int korisnikId,
                             LocalDateTime pocetak, LocalDateTime kraj, StatusRezervacije status,
                             Integer kmPriVracanju, LocalDateTime kreirana) {

    public static RezervacijaDto from(Rezervacija r) {
        return new RezervacijaDto(r.getId(), r.getVozilo().getId(), r.getVozilo().getRegistracija(),
                r.getKorisnik().getId(), r.getPocetak(), r.getKraj(), r.getStatus(),
                r.getKmPriVracanju(), r.getKreirana());
    }
}
