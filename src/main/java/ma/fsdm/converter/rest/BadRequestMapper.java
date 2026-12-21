package ma.fsdm.converter.rest;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/** Une erreur dans les données de l'utilisateur devient une réponse 400 avec un message lisible (sinon : 500). */
@Provider
public class BadRequestMapper implements ExceptionMapper<IllegalArgumentException> {

    @Override
    public Response toResponse(IllegalArgumentException e) {
        return Response.status(Response.Status.BAD_REQUEST)
                .type("text/plain;charset=UTF-8")
                .entity(e.getMessage())
                .build();
    }
}
