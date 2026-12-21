package ma.fsdm.converter.rest;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;

/** Active Jakarta REST : toutes les ressources répondent sous /api. */
@ApplicationPath("/api")
public class RestApplication extends Application {
}
