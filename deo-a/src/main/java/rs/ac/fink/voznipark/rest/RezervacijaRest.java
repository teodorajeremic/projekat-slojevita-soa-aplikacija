package rs.ac.fink.voznipark.rest;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import rs.ac.fink.voznipark.dto.CreateRezervacijaRequest;
import rs.ac.fink.voznipark.dto.PageDto;
import rs.ac.fink.voznipark.dto.RezervacijaDto;
import rs.ac.fink.voznipark.dto.VracanjeRequest;
import rs.ac.fink.voznipark.service.RezervacijaService;

import java.net.URI;

// REST resurs za rezervacije
// kao VoziloRest: samo poziva servis i vraca DTO, greske hvata GlobalExceptionMapper
@Path("api/rezervacije")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class RezervacijaRest {

    private final RezervacijaService service = new RezervacijaService();

    // GET /api/rezervacije?voziloId=1&status=AKTIVNA&page=0&size=20
    // filteri se primaju kao tekst, kao kod vozila, da bi neispravna vrednost bila 400
    @GET
    public PageDto<RezervacijaDto> findAll(@QueryParam("voziloId") String voziloId,
                                           @QueryParam("status") String status,
                                           @QueryParam("page") @DefaultValue("0") int page,
                                           @QueryParam("size") @DefaultValue("20") int size) {
        return service.findAll(voziloId, status, page, size);
    }

    @GET
    @Path("{id}")
    public RezervacijaDto findById(@PathParam("id") int id) {
        return service.findById(id);
    }

    // sa adresom nove rezervacije
    @POST
    public Response create(CreateRezervacijaRequest req, @Context UriInfo uriInfo) {
        RezervacijaDto created = service.create(req);
        URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(created.id())).build();
        return Response.created(location).entity(created).build();
    }

    // POST /api/rezervacije/{id}/otkazivanje (bez body-ja)
    @POST
    @Path("{id}/otkazivanje")
    @Consumes(MediaType.WILDCARD)
    public RezervacijaDto otkazi(@PathParam("id") int id) {
        return service.otkazi(id);
    }

    // POST /api/rezervacije/{id}/vracanje  sa body-jem { "kilometraza": 54000 }
    @POST
    @Path("{id}/vracanje")
    public RezervacijaDto vrati(@PathParam("id") int id, VracanjeRequest req) {
        return service.vrati(id, req);
    }
}
