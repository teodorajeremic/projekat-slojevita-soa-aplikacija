package rs.ac.fink.voznipark.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;


 // jedinstveni format greske, isti kao Spring-ov ProblemDetail za deo b,
 // da bi se ista Postman kolekcija koristila za oba

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorDto(String type, String title, int status, String detail, String instance,
                       Map<String, String> errors) {

    public static ErrorDto of(int status, String detail, String instance, Map<String, String> errors) {
        return new ErrorDto("about:blank", titleFor(status), status, detail, instance, errors);
    }

    private static String titleFor(int status) {
        return switch (status) {
            case 400 -> "Neispravan zahtev";
            case 404 -> "Nije pronadjeno";
            case 409 -> "Krsenje poslovnog pravila";
            case 500 -> "Greska na serveru";
            default -> "Greska";
        };
    }
}
