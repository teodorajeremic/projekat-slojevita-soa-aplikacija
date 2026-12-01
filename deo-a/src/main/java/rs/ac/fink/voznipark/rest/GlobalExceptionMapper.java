package rs.ac.fink.voznipark.rest;

import com.fasterxml.jackson.core.JsonProcessingException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import rs.ac.fink.voznipark.dto.ErrorDto;
import rs.ac.fink.voznipark.exception.ApiException;
import rs.ac.fink.voznipark.exception.ValidationException;

import java.util.Map;


 // svaka greska prolazi kroz ovu klasu i dobija isti json format
 // u delu b isto ce raditi @RestControllerAdvice

 // NotFoundException      -> 404
 // ValidationException    -> 400 (sa greskama po poljima)
 // BusinessException      -> 409
 // neispravan JSON        -> 400
 // greske samog Jersey-ja -> njihov status
 //  sve ostalo             -> 500

@Provider
public class GlobalExceptionMapper implements ExceptionMapper<Throwable> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(Throwable e) {
        int status;
        String detail;
        Map<String, String> errors = null;

        if (e instanceof ApiException api) {
            status = api.getStatus();
            detail = api.getMessage();
            if (api instanceof ValidationException ve) {
                errors = ve.getErrors();
            }
        } else if (e instanceof JsonProcessingException json) {
            status = 400;
            detail = "Neispravan JSON: " + json.getOriginalMessage();
        } else if (e instanceof WebApplicationException web) {
            status = web.getResponse().getStatus();
            detail = web.getMessage();
        } else {
            e.printStackTrace();
            status = 500;
            detail = "Neocekivana greska na serveru";
        }

        return Response.status(status)
                .type("application/problem+json")
                .entity(ErrorDto.of(status, detail, "/" + uriInfo.getPath(), errors))
                .build();
    }
}
