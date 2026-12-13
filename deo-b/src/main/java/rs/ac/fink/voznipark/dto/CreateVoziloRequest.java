package rs.ac.fink.voznipark.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import rs.ac.fink.voznipark.entity.Kategorija;

// telo zahteva POST /api/vozila
// pravila su anotacije na poljima, a proverava ih @Valid u kontroleru
// u delu A isto je radila metoda validate() sa klasom Validacija
public record CreateVoziloRequest(
        @NotBlank(message = "Polje je obavezno")
        @Size(max = 20, message = "Najvise 20 znakova")
        String registracija,

        @NotBlank(message = "Polje je obavezno")
        @Size(max = 50, message = "Najvise 50 znakova")
        String marka,

        @NotBlank(message = "Polje je obavezno")
        @Size(max = 50, message = "Najvise 50 znakova")
        String model,

        @NotNull(message = "Polje je obavezno")
        @Min(value = 1990, message = "Vrednost mora biti izmedju 1990 i 2030")
        @Max(value = 2030, message = "Vrednost mora biti izmedju 1990 i 2030")
        Integer godinaProizvodnje,

        @NotNull(message = "Polje je obavezno")
        Kategorija kategorija,

        @NotNull(message = "Polje je obavezno")
        @Min(value = 0, message = "Vrednost mora biti izmedju 0 i 2000000")
        @Max(value = 2_000_000, message = "Vrednost mora biti izmedju 0 i 2000000")
        Integer kilometraza) {
}
