package rs.ac.fink.voznipark.dto;

import rs.ac.fink.voznipark.model.Kategorija;
import rs.ac.fink.voznipark.model.StatusVozila;
import rs.ac.fink.voznipark.model.Vozilo;

// vozilo kako ga vidi klijent
// REST sloj nikad ne vraca model (entitet), samo DTO
public record VoziloDto(int id, String registracija, String marka, String model, int godinaProizvodnje,
                        Kategorija kategorija, StatusVozila status, int kilometraza,
                        int kmPoslednjegServisa) {

    public static VoziloDto from(Vozilo v) {
        return new VoziloDto(v.getId(), v.getRegistracija(), v.getMarka(), v.getModel(),
                v.getGodinaProizvodnje(), v.getKategorija(), v.getStatus(), v.getKilometraza(),
                v.getKmPoslednjegServisa());
    }
}
