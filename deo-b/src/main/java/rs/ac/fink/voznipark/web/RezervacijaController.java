package rs.ac.fink.voznipark.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import rs.ac.fink.voznipark.dto.CreateRezervacijaRequest;
import rs.ac.fink.voznipark.dto.PageDto;
import rs.ac.fink.voznipark.dto.RezervacijaDto;
import rs.ac.fink.voznipark.dto.VracanjeRequest;
import rs.ac.fink.voznipark.service.RezervacijaService;

import java.net.URI;

// REST kontroler za rezervacije (u delu A: RezervacijaRest), iste putanje i isti odgovori
@Tag(name = "Rezervacije", description = "Rezervacija vozila, otkazivanje i vracanje sa upisom kilometraze")
@RestController
@RequestMapping("/api/rezervacije")
public class RezervacijaController {

    private final RezervacijaService service;

    public RezervacijaController(RezervacijaService service) {
        this.service = service;
    }

    // GET /api/rezervacije?voziloId=1&status=AKTIVNA&page=0&size=20
    @Operation(summary = "Lista rezervacija sa filterom po vozilu i statusu i stranicenjem",
               description = "status: AKTIVNA, OTKAZANA, ZAVRSENA (400 za nepoznatu vrednost)")
    @GetMapping
    public PageDto<RezervacijaDto> findAll(@RequestParam(name = "voziloId", required = false) String voziloId,
                                           @RequestParam(name = "status", required = false) String status,
                                           @RequestParam(name = "page", defaultValue = "0") int page,
                                           @RequestParam(name = "size", defaultValue = "20") int size) {
        return service.findAll(voziloId, status, page, size);
    }

    @Operation(summary = "Jedna rezervacija (404 ako ne postoji)")
    @GetMapping("/{id}")
    public RezervacijaDto findById(@PathVariable("id") int id) {
        return service.findById(id);
    }

    // 201 Created, sa adresom nove rezervacije u zaglavlju Location
    @Operation(summary = "Rezervacija vozila za termin (400 za neispravan termin, 404, 409 za zauzet termin ili vozilo koje nije dostupno)",
               description = "Termin najvise 4 dana, pocetak ne sme biti u proslosti; korisnik najvise 2 aktivne rezervacije. "
                       + "Zastita od istovremenih zahteva bira se u application.yml (rezervacija.zastita)")
    @PostMapping
    public ResponseEntity<RezervacijaDto> create(@Valid @RequestBody CreateRezervacijaRequest req) {
        RezervacijaDto created = service.create(req);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    // POST /api/rezervacije/{id}/otkazivanje (bez body-ja)
    @Operation(summary = "Otkazivanje rezervacije (409 ako nije aktivna ili je vec pocela)")
    @PostMapping("/{id}/otkazivanje")
    public RezervacijaDto otkazi(@PathVariable("id") int id) {
        return service.otkazi(id);
    }

    // POST /api/rezervacije/{id}/vracanje  sa body-jem { "kilometraza": 54000 }
    @Operation(summary = "Vracanje vozila sa upisom kilometraze (409 ako rezervacija nije aktivna ili je kilometraza manja)",
               description = "Ako je od poslednjeg servisa predjeno 14.000 km ili vise, vozilo automatski ide na servis")
    @PostMapping("/{id}/vracanje")
    public RezervacijaDto vrati(@PathVariable("id") int id, @Valid @RequestBody VracanjeRequest req) {
        return service.vrati(id, req);
    }
}
