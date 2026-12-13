package rs.ac.fink.voznipark.rest;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import rs.ac.fink.voznipark.dto.CreateVoziloRequest;
import rs.ac.fink.voznipark.dto.PageDto;
import rs.ac.fink.voznipark.dto.UpdateVoziloRequest;
import rs.ac.fink.voznipark.dto.VoziloDto;
import rs.ac.fink.voznipark.service.VoziloService;

import java.net.URI;

// REST resurs za vozila
// zna samo za servis i DTO-ove, ne radi sa bazom

@Path("api/vozila")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class VoziloRest {

    private final VoziloService service = new VoziloService();

    // GET /api/vozila?status=&kategorija=&page=&size=//
    // filteri
    @GET
    public PageDto<VoziloDto> findAll(@QueryParam("status") String status,
                                      @QueryParam("kategorija") String kategorija,
                                      @QueryParam("page") @DefaultValue("0") int page,
                                      @QueryParam("size") @DefaultValue("20") int size) {
        return service.findAll(status, kategorija, page, size);
    }

    @GET
    @Path("{id}")
    public VoziloDto findById(@PathParam("id") int id) {
        return service.findById(id);
    }

    @POST
    public Response create(CreateVoziloRequest req, @Context UriInfo uriInfo) {
        VoziloDto created = service.create(req);
        URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(created.id())).build();
        return Response.created(location).entity(created).build();
    }

    @PUT
    @Path("{id}")
    public VoziloDto update(@PathParam("id") int id, UpdateVoziloRequest req) {
        return service.update(id, req);
    }

    @DELETE
    @Path("{id}")
    public Response delete(@PathParam("id") int id) {
        service.delete(id);
        return Response.noContent().build();
    }

    // POST /api/vozila/{id}/zavrsetak-servisa (bez body-ja)
    @POST
    @Path("{id}/zavrsetak-servisa")
    @Consumes(MediaType.WILDCARD)
    public VoziloDto zavrsiServis(@PathParam("id") int id) {
        return service.zavrsiServis(id);
    }
}
