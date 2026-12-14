package rs.ac.fink.voznipark.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import rs.ac.fink.voznipark.dto.CreateVoziloRequest;
import rs.ac.fink.voznipark.dto.PageDto;
import rs.ac.fink.voznipark.dto.UpdateVoziloRequest;
import rs.ac.fink.voznipark.dto.VoziloDto;
import rs.ac.fink.voznipark.service.VoziloService;

import java.net.URI;

// REST kontroler za vozila (u delu A: VoziloRest), iste putanje i isti odgovori
// zna samo za servis i DTO-ove
// greske hvata GlobalExceptionHandler
// @Tag i @Operation su samo opisi za Swagger UI, ne menjaju ponasanje
@Tag(name = "Vozila", description = "Vozila voznog parka: pregled, dodavanje, izmena, otpis i servis")
@RestController
@RequestMapping("/api/vozila")
public class VoziloController {

    private final VoziloService service;

    public VoziloController(VoziloService service) {
        this.service = service;
    }

    // GET /api/vozila?status=DOSTUPNO&kategorija=KOMBI&page=0&size=20
    // filteri su tekst, kao u delu A, da bi nepostojeca vrednost bila nasa poruka 400
    @Operation(summary = "Lista vozila sa filterom po statusu i kategoriji i stranicenjem",
               description = "status: DOSTUPNO, NA_SERVISU, OTPISANO; kategorija: PUTNICKO, KOMBI, TERETNO (400 za nepoznatu vrednost)")
    @GetMapping
    public PageDto<VoziloDto> findAll(@RequestParam(name = "status", required = false) String status,
                                      @RequestParam(name = "kategorija", required = false) String kategorija,
                                      @RequestParam(name = "page", defaultValue = "0") int page,
                                      @RequestParam(name = "size", defaultValue = "20") int size) {
        return service.findAll(status, kategorija, page, size);
    }

    @Operation(summary = "Jedno vozilo (404 ako ne postoji)")
    @GetMapping("/{id}")
    public VoziloDto findById(@PathVariable("id") int id) {
        return service.findById(id);
    }

    // 201 Created, sa adresom novog vozila u zaglavlju Location
    @Operation(summary = "Novo vozilo (400 ako polja nisu ispravna, 409 ako je registracija zauzeta ili je vozni park pun)")
    @PostMapping
    public ResponseEntity<VoziloDto> create(@Valid @RequestBody CreateVoziloRequest req) {
        VoziloDto created = service.create(req);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Izmena opisnih podataka vozila (404, 409 za otpisano vozilo ili zauzetu registraciju)")
    @PutMapping("/{id}")
    public VoziloDto update(@PathVariable("id") int id, @Valid @RequestBody UpdateVoziloRequest req) {
        return service.update(id, req);
    }

    // 204 No Content; brisanje je otpis vozila
    @Operation(summary = "Otpis vozila (204; 409 ako vozilo ima aktivne rezervacije)",
               description = "Vozilo se ne brise iz baze, vec dobija status OTPISANO")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") int id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    // POST /api/vozila/{id}/zavrsetak-servisa (bez body-ja)
    @Operation(summary = "Zavrsetak servisa (409 ako vozilo nije na servisu)",
               description = "Vozilo je ponovo DOSTUPNO, a brojanje km do sledeceg servisa krece ispocetka")
    @PostMapping("/{id}/zavrsetak-servisa")
    public VoziloDto zavrsiServis(@PathVariable("id") int id) {
        return service.zavrsiServis(id);
    }
}
