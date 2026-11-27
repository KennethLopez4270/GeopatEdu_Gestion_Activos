package bo.gob.lapaz.geopatedu.common.security;

import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Objects;

/**
 * Resuelve la identidad y permisos del operador autenticado con prioridad absoluta
 * sobre los atributos establecidos por {@link JwtAuthenticationFilter} (y en su defecto
 * el header Authorization Bearer), cayendo al parámetro/DTO únicamente cuando no existe
 * contexto HTTP autenticado (p. ej. pruebas unitarias directas o @WebMvcTest).
 */
@Slf4j
@Component
public class OperadorAutenticadoResolver {

    public static final String ATTR_ID_USUARIO = "geopatedu.auth.idUsuario";
    public static final String ATTR_ROL = "geopatedu.auth.rol";
    public static final String ATTR_ID_UE = "geopatedu.auth.idUe";

    private static volatile ObjectProvider<JwtService> ultimoJwtServiceProvider;

    private final ObjectProvider<JwtService> jwtServiceProvider;

    public OperadorAutenticadoResolver(ObjectProvider<JwtService> jwtServiceProvider) {
        this.jwtServiceProvider = jwtServiceProvider;
        ultimoJwtServiceProvider = jwtServiceProvider;
    }

    public Integer resolverIdUsuario(Integer fallback) {
        return resolverIdUsuario(null, fallback);
    }

    public Integer resolverIdUsuario(String authHeader, Integer fallback) {
        return resolverIdUsuarioEstatico(
                jwtServiceProvider != null ? jwtServiceProvider.getIfAvailable() : null,
                authHeader,
                fallback);
    }

    public Integer resolverRol(Integer fallback) {
        return resolverRol(null, fallback);
    }

    public Integer resolverRol(String authHeader, Integer fallback) {
        return resolverRolEstatico(
                jwtServiceProvider != null ? jwtServiceProvider.getIfAvailable() : null,
                authHeader,
                fallback);
    }

    public Integer resolverIdUe(Integer fallback) {
        return resolverIdUeEstatico(
                jwtServiceProvider != null ? jwtServiceProvider.getIfAvailable() : null,
                null,
                fallback);
    }

    public void exigirRolUbmSiAutenticado(String authHeader, String mensaje) {
        exigirRolUbmSiAutenticadoEstatico(
                jwtServiceProvider != null ? jwtServiceProvider.getIfAvailable() : null,
                authHeader,
                mensaje);
    }

    public static Integer resolverIdUsuarioEstatico(JwtService jwtService, String authHeader, Integer fallback) {
        HttpServletRequest request = obtenerRequestActual();
        if (request != null) {
            Integer attrId = convertirEntero(request.getAttribute(ATTR_ID_USUARIO));
            if (attrId != null) {
                return attrId;
            }
            if (authHeader == null) {
                authHeader = request.getHeader("Authorization");
            }
        }

        Claims claims = extraerClaimsBearer(jwtService, authHeader);
        if (claims != null) {
            Integer tokenId = convertirEntero(claims.get("idUsuario"));
            if (tokenId != null) {
                return tokenId;
            }
        }
        return fallback;
    }

    public static Integer resolverRolEstatico(JwtService jwtService, String authHeader, Integer fallback) {
        HttpServletRequest request = obtenerRequestActual();
        if (request != null) {
            Integer attrRol = convertirEntero(request.getAttribute(ATTR_ROL));
            if (attrRol != null) {
                return attrRol;
            }
            if (authHeader == null) {
                authHeader = request.getHeader("Authorization");
            }
        }

        Claims claims = extraerClaimsBearer(jwtService, authHeader);
        if (claims != null) {
            Integer tokenRol = convertirEntero(claims.get("rol"));
            if (tokenRol != null) {
                return tokenRol;
            }
        }
        return fallback;
    }

    public static Integer resolverIdUeEstatico(JwtService jwtService, String authHeader, Integer fallback) {
        HttpServletRequest request = obtenerRequestActual();
        if (request != null) {
            Integer attrUe = convertirEntero(request.getAttribute(ATTR_ID_UE));
            if (attrUe != null) {
                return attrUe;
            }
            if (authHeader == null) {
                authHeader = request.getHeader("Authorization");
            }
        }

        Claims claims = extraerClaimsBearer(jwtService, authHeader);
        if (claims != null) {
            Integer tokenUe = convertirEntero(claims.get("idUe"));
            if (tokenUe != null) {
                return tokenUe;
            }
        }
        return fallback;
    }

    public static void exigirRolUbmSiAutenticadoEstatico(JwtService jwtService, String authHeader, String mensaje) {
        Integer rol = resolverRolEstatico(jwtService, authHeader, null);
        if (rol != null && !Objects.equals(rol, 1)) {
            throw new SecurityException(mensaje);
        }
    }

    public static HttpServletRequest obtenerRequestActual() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes servletAttrs) {
            return servletAttrs.getRequest();
        }
        return null;
    }

    private static Claims extraerClaimsBearer(JwtService jwtService, String authHeader) {
        JwtService efectivo = jwtService;
        if (efectivo == null && ultimoJwtServiceProvider != null) {
            try {
                efectivo = ultimoJwtServiceProvider.getIfAvailable();
            } catch (Exception ignored) {
                efectivo = null;
            }
        }
        if (efectivo == null || authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        String token = authHeader.substring(7).trim();
        if (token.isEmpty()) {
            return null;
        }
        try {
            return efectivo.extraerClaims(token);
        } catch (Exception ex) {
            log.debug("No se pudo extraer claims JWT en OperadorAutenticadoResolver: {}", ex.getMessage());
            return null;
        }
    }

    private static Integer convertirEntero(Object valor) {
        if (valor instanceof Number num) {
            return num.intValue();
        }
        if (valor instanceof String str && !str.isBlank()) {
            try {
                return Integer.valueOf(str.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
