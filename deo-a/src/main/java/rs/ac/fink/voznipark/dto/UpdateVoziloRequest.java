package rs.ac.fink.voznipark.dto;

import rs.ac.fink.voznipark.model.Kategorija;

// telo zahteva PUT /api/vozila/{id}
// menjaju se samo opisni podaci vozila

public record UpdateVoziloRequest(String registracija, String marka, String model,
                                  Integer godinaProizvodnje, Kategorija kategorija) {

    public void validate() {
        new Validacija()
                .tekst("registracija", registracija, 20)
                .tekst("marka", marka, 50)
                .tekst("model", model, 50)
                .broj("godinaProizvodnje", godinaProizvodnje, 1990, 2030)
                .obavezno("kategorija", kategorija)
                .proveri();
    }
}
