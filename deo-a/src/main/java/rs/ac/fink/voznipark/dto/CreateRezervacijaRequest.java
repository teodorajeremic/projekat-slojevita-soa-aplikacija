package rs.ac.fink.voznipark.dto;

import rs.ac.fink.voznipark.config.PoslovnaPravila;
import rs.ac.fink.voznipark.exception.ValidationException;

import java.time.LocalDateTime;

// telo zahteva POST /api/rezervacije
// klijent salje samo koje vozilo, ko rezervise i termin; status i vreme kreiranja odredjuje servis
// datumi se salju kao tekst, na primer "2027-03-01T09:00:00"
public record CreateRezervacijaRequest(Integer voziloId, Integer korisnikId,
                                       LocalDateTime pocetak, LocalDateTime kraj) {

    public void validate() {
        // 1. sva polja su obavezna (vraca sve greske zajedno, po poljima)
        new Validacija()
                .obavezno("voziloId", voziloId)
                .obavezno("korisnikId", korisnikId)
                .obavezno("pocetak", pocetak)
                .obavezno("kraj", kraj)
                .proveri();

        // 2. provere termina (ovde su sigurno popunjeni pocetak i kraj)
        if (!pocetak.isBefore(kraj)) {
            throw new ValidationException("Pocetak mora biti pre kraja");
        }
        if (pocetak.isBefore(LocalDateTime.now())) {
            throw new ValidationException("Pocetak ne sme biti u proslosti");
        }
        if (kraj.isAfter(pocetak.plusDays(PoslovnaPravila.NAJDUZI_TERMIN_DANA))) {
            throw new ValidationException("Termin moze trajati najvise "
                    + PoslovnaPravila.NAJDUZI_TERMIN_DANA + " dana");
        }
    }
}
