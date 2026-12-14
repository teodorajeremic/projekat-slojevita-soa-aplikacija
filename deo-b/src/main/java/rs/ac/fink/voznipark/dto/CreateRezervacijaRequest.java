package rs.ac.fink.voznipark.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

// telo zahteva POST /api/rezervacije
// datumi se salju kao tekst, na primer "2027-03-01T09:00:00"
// ovde su samo provere "polje je obavezno"
// provere termina (pocetak pre kraja, ne u proslosti, najvise 4 dana) su u servisu,
// jer porede dva polja i trenutno vreme
public record CreateRezervacijaRequest(
        @NotNull(message = "Polje je obavezno")
        Integer voziloId,

        @NotNull(message = "Polje je obavezno")
        Integer korisnikId,

        @NotNull(message = "Polje je obavezno")
        LocalDateTime pocetak,

        @NotNull(message = "Polje je obavezno")
        LocalDateTime kraj) {
}
