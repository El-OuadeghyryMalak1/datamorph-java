package ma.fsdm.converter.rest;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import ma.fsdm.converter.ConverterService;
import ma.fsdm.converter.XsdValidator;

import java.util.List;

/**
 * POST /api/convert   { from, to, input }  ->  { result }
 * POST /api/validate  { xml, xsd }         ->  { valid, errors }
 * Une erreur dans les données donne 400 { error } (voir BadRequestMapper).
 */
@Path("/")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class ApiResource {

    public record ConvertRequest(String from, String to, String input) {
    }

    public record ConvertResponse(String result) {
    }

    public record ValidateRequest(String xml, String xsd) {
    }

    public record ValidateResponse(boolean valid, List<String> errors) {
    }

    @POST
    @Path("convert")
    public ConvertResponse convert(ConvertRequest request) {
        if (request == null) throw new IllegalArgumentException("Corps manquant : { \"from\", \"to\", \"input\" } attendu.");
        return new ConvertResponse(ConverterService.convert(request.from(), request.to(), request.input()));
    }

    @POST
    @Path("validate")
    public ValidateResponse validate(ValidateRequest request) {
        if (request == null) throw new IllegalArgumentException("Corps manquant : { \"xml\", \"xsd\" } attendu.");
        List<String> errors = XsdValidator.validate(request.xml(), request.xsd());
        return new ValidateResponse(errors.isEmpty(), errors);
    }
}
