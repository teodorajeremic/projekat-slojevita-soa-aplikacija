package rs.ac.fink.voznipark.rest;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import rs.ac.fink.voznipark.dto.VoziloDto;
import rs.ac.fink.voznipark.service.VoziloService;

// REST resurs za vozila
// zna samo za servis i DTO-ove, ne radi sa bazom

@Path("api/vozila")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class VoziloRest {

    private final VoziloService service = new VoziloService();

    @GET
    @Path("{id}")
    public VoziloDto findById(@PathParam("id") int id) {
        return service.findById(id);
    }
}
