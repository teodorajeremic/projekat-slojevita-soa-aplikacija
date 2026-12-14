package rs.ac.fink.voznipark.dto;

import rs.ac.fink.voznipark.model.Rezervacija;
import rs.ac.fink.voznipark.model.StatusRezervacije;

import java.time.LocalDateTime;

// rezervacija kako je vidi klijent
public record RezervacijaDto(int id, int voziloId, String registracija, int korisnikId, LocalDateTime pocetak,
                             LocalDateTime kraj, StatusRezervacije status, Integer kmPriVracanju,
                             LocalDateTime kreirana) {

    public static RezervacijaDto from(Rezervacija r) {
        return new RezervacijaDto(r.getId(), r.getVoziloId(), r.getRegistracija(), r.getKorisnikId(), r.getPocetak(),
                r.getKraj(), r.getStatus(), r.getKmPriVracanju(), r.getKreirana());
    }
}
