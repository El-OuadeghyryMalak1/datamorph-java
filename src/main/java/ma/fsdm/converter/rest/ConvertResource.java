package ma.fsdm.converter.rest;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import ma.fsdm.converter.ConverterService;

/** POST /api/convert/{mode} avec le corps { "input": "...", "xsd": "..." } ; renvoie le texte converti. */
@Path("/convert")
public class ConvertResource {

    /** Corps de la requête. xsd est optionnel. */
    public record ConvertRequest(String input, String xsd) {
    }

    @POST
    @Path("/{mode}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces("text/plain;charset=UTF-8")
    public String convert(@PathParam("mode") String mode, ConvertRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Corps manquant : envoyer { \"input\": \"...\", \"xsd\": \"...\" }.");
        }
        return ConverterService.convert(mode, request.input(), request.xsd());
    }
}
