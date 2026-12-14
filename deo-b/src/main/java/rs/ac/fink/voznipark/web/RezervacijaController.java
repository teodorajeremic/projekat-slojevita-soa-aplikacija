package rs.ac.fink.voznipark.web;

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
@RestController
@RequestMapping("/api/rezervacije")
public class RezervacijaController {

    private final RezervacijaService service;

    public RezervacijaController(RezervacijaService service) {
        this.service = service;
    }

    // GET /api/rezervacije?voziloId=1&status=AKTIVNA&page=0&size=20
    @GetMapping
    public PageDto<RezervacijaDto> findAll(@RequestParam(name = "voziloId", required = false) String voziloId,
                                           @RequestParam(name = "status", required = false) String status,
                                           @RequestParam(name = "page", defaultValue = "0") int page,
                                           @RequestParam(name = "size", defaultValue = "20") int size) {
        return service.findAll(voziloId, status, page, size);
    }

    @GetMapping("/{id}")
    public RezervacijaDto findById(@PathVariable("id") int id) {
        return service.findById(id);
    }

    // 201 Created, sa adresom nove rezervacije u zaglavlju Location
    @PostMapping
    public ResponseEntity<RezervacijaDto> create(@Valid @RequestBody CreateRezervacijaRequest req) {
        RezervacijaDto created = service.create(req);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    // POST /api/rezervacije/{id}/otkazivanje (bez body-ja)
    @PostMapping("/{id}/otkazivanje")
    public RezervacijaDto otkazi(@PathVariable("id") int id) {
        return service.otkazi(id);
    }

    // POST /api/rezervacije/{id}/vracanje  sa body-jem { "kilometraza": 54000 }
    @PostMapping("/{id}/vracanje")
    public RezervacijaDto vrati(@PathVariable("id") int id, @Valid @RequestBody VracanjeRequest req) {
        return service.vrati(id, req);
    }
}
