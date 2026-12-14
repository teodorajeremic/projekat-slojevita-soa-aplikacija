package rs.ac.fink.voznipark.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import rs.ac.fink.voznipark.dto.CreateRezervacijaRequest;
import rs.ac.fink.voznipark.dto.RezervacijaDto;
import rs.ac.fink.voznipark.entity.StatusRezervacije;
import rs.ac.fink.voznipark.exception.BusinessException;
import rs.ac.fink.voznipark.exception.NotFoundException;
import rs.ac.fink.voznipark.service.RezervacijaService;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// @WebMvcTest: podize samo web sloj (kontroler + GlobalExceptionHandler), bez baze
// servis je zamenjen mock-om (@MockitoBean): "lazni" servis kome sami kazemo sta da vrati
// tako proveravamo samo ono sto radi kontroler: putanje, statusne kodove, JSON i validaciju
@WebMvcTest(RezervacijaController.class)
class RezervacijaControllerTest {

    @Autowired
    MockMvc mvc;   // salje HTTP zahteve kontroleru bez pravog servera

    @MockitoBean
    RezervacijaService service;

    static final String ISPRAVAN_ZAHTEV = """
            {"voziloId": 4, "korisnikId": 3, "pocetak": "2030-03-01T09:00:00", "kraj": "2030-03-03T09:00:00"}
            """;

    @Test
    void uspesnaRezervacijaDaje201ILocation() throws Exception {
        RezervacijaDto dto = new RezervacijaDto(7, 4, "BG-309-AC", 3,
                LocalDateTime.of(2030, 3, 1, 9, 0), LocalDateTime.of(2030, 3, 3, 9, 0),
                StatusRezervacije.AKTIVNA, null, LocalDateTime.of(2026, 12, 14, 12, 0));
        when(service.create(any(CreateRezervacijaRequest.class))).thenReturn(dto);

        mvc.perform(post("/api/rezervacije").contentType(MediaType.APPLICATION_JSON).content(ISPRAVAN_ZAHTEV))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/rezervacije/7")))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.registracija").value("BG-309-AC"))
                .andExpect(jsonPath("$.pocetak").value("2030-03-01T09:00:00"));
    }

    // prazno telo: @Valid odbija zahtev pre servisa, sa greskom za svako polje
    @Test
    void praznoTeloDaje400SaGreskamaPoPoljima() throws Exception {
        mvc.perform(post("/api/rezervacije").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.voziloId").value("Polje je obavezno"))
                .andExpect(jsonPath("$.errors.korisnikId").exists())
                .andExpect(jsonPath("$.errors.pocetak").exists())
                .andExpect(jsonPath("$.errors.kraj").exists());

        verifyNoInteractions(service);   // servis nije ni pozvan
    }

    // greska poslovnog pravila iz servisa postaje 409 ProblemDetail
    @Test
    void zauzetTerminDaje409() throws Exception {
        when(service.create(any(CreateRezervacijaRequest.class)))
                .thenThrow(new BusinessException("Vozilo je vec rezervisano u tom terminu"));

        mvc.perform(post("/api/rezervacije").contentType(MediaType.APPLICATION_JSON).content(ISPRAVAN_ZAHTEV))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Krsenje poslovnog pravila"))
                .andExpect(jsonPath("$.detail").value("Vozilo je vec rezervisano u tom terminu"));
    }

    @Test
    void nepostojecaRezervacijaDaje404() throws Exception {
        when(service.findById(999)).thenThrow(new NotFoundException("Rezervacija", 999));

        mvc.perform(get("/api/rezervacije/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Nije pronadjeno"))
                .andExpect(jsonPath("$.detail").value("Rezervacija sa id 999 ne postoji"));
    }

    @Test
    void vracanjeBezKilometrazeDaje400() throws Exception {
        mvc.perform(post("/api/rezervacije/1/vracanje").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.kilometraza").value("Polje je obavezno"));

        verifyNoInteractions(service);
    }
}
