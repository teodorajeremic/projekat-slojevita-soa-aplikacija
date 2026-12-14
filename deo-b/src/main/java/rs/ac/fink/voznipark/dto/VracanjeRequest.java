package rs.ac.fink.voznipark.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// telo zahteva POST /api/rezervacije/{id}/vracanje
public record VracanjeRequest(
        @NotNull(message = "Polje je obavezno")
        @Min(value = 0, message = "Vrednost mora biti izmedju 0 i 2000000")
        @Max(value = 2_000_000, message = "Vrednost mora biti izmedju 0 i 2000000")
        Integer kilometraza) {
}
