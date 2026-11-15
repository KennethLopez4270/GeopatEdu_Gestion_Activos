package bo.gob.lapaz.geopatedu.seguridad.service;

import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import io.jsonwebtoken.Claims;

public interface JwtService {

    String generarToken(Usuario usuario);

    boolean validarToken(String token);

    Claims extraerClaims(String token);
}

