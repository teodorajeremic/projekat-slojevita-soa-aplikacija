package rs.ac.fink.voznipark.dto;

import rs.ac.fink.voznipark.model.Kategorija;

// POST /api/vozila
public record CreateVoziloRequest(String registracija, String marka, String model,
                                  Integer godinaProizvodnje, Kategorija kategorija, Integer kilometraza) {

    public void validate() {
        new Validacija()
                .tekst("registracija", registracija, 20)
                .tekst("marka", marka, 50)
                .tekst("model", model, 50)
                .broj("godinaProizvodnje", godinaProizvodnje, 1990, 2030)
                .obavezno("kategorija", kategorija)
                .broj("kilometraza", kilometraza, 0, 2_000_000)
                .proveri();
    }
}
