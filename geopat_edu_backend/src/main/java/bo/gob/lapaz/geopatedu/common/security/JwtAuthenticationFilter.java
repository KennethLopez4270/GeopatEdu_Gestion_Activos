package bo.gob.lapaz.geopatedu.common.security;

import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Filtro HTTP transversal basado en {@link OncePerRequestFilter} que protege todas las rutas /api/**
 * mediante validación criptográfica del JWT y verificación de vigencia del usuario en BD (marcaBaja == false).
 */
@Slf4j
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String JSON_UNAUTHORIZED =
            "{\"status\":401,\"error\":\"Unauthorized\",\"mensaje\":\"Sesión inválida o expirada. Inicie sesión nuevamente.\"}";

    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        if (esRutaPublica(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.warn("Acceso rechazado (401): falta header Authorization Bearer en {} {}",
                    request.getMethod(), request.getRequestURI());
            responderUnauthorized(response);
            return;
        }

        String token = authHeader.substring(7).trim();
        if (token.isEmpty() || !jwtService.validarToken(token)) {
            log.warn("Acceso rechazado (401): token JWT inválido o expirado en {} {}",
                    request.getMethod(), request.getRequestURI());
            responderUnauthorized(response);
            return;
        }

        Claims claims;
        try {
            claims = jwtService.extraerClaims(token);
        } catch (Exception ex) {
            log.warn("Acceso rechazado (401): error extrayendo claims JWT: {}", ex.getMessage());
            responderUnauthorized(response);
            return;
        }

        Integer idUsuario = extraerEntero(claims.get("idUsuario"));
        if (idUsuario == null) {
            log.warn("Acceso rechazado (401): token sin claim idUsuario válido");
            responderUnauthorized(response);
            return;
        }

        Optional<Usuario> usuarioOpt = usuarioRepository.findById(idUsuario);
        if (usuarioOpt.isEmpty() || Boolean.TRUE.equals(usuarioOpt.get().getMarcaBaja())) {
            log.warn("Acceso rechazado (401): usuario ID {} inexistente o con baja lógica activa", idUsuario);
            responderUnauthorized(response);
            return;
        }

        Usuario usuario = usuarioOpt.get();
        Integer rol = usuario.getRol() != null ? usuario.getRol() : extraerEntero(claims.get("rol"));
        // Usar siempre la U.E. vigente en BD (null si fue desvinculado; nunca caer al claim viejo del JWT)
        Integer idUe = (usuario.getUnidadEducativa() != null && usuario.getUnidadEducativa().getIdUe() != null)
                ? usuario.getUnidadEducativa().getIdUe()
                : null;

        request.setAttribute(OperadorAutenticadoResolver.ATTR_ID_USUARIO, usuario.getIdUsuario());
        if (rol != null) {
            request.setAttribute(OperadorAutenticadoResolver.ATTR_ROL, rol);
        }
        if (idUe != null) {
            request.setAttribute(OperadorAutenticadoResolver.ATTR_ID_UE, idUe);
        } else {
            request.removeAttribute(OperadorAutenticadoResolver.ATTR_ID_UE);
        }

        filterChain.doFilter(request, response);
    }

    boolean esRutaPublica(HttpServletRequest request) {
        String method = request.getMethod();
        if ("OPTIONS".equalsIgnoreCase(method)) {
            return true;
        }

        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)) {
            uri = uri.substring(contextPath.length());
        }

        if (uri == null) {
            return false;
        }

        // Rutas de documentación OpenAPI / Swagger / manejo de errores y recursos no-/api
        if (uri.equals("/error")
                || uri.startsWith("/error/")
                || uri.equals("/swagger-ui.html")
                || uri.startsWith("/swagger-ui/")
                || uri.startsWith("/v3/api-docs")
                || !uri.startsWith("/api/")) {
            return true;
        }

        // Login público
        if ("POST".equalsIgnoreCase(method) && uri.equals("/api/seguridad/usuarios/login")) {
            return true;
        }

        // Healthchecks públicos
        if ("GET".equalsIgnoreCase(method)
                && (uri.equals("/api/health")
                        || uri.startsWith("/api/health/")
                        || uri.equals("/api/v1/health")
                        || uri.startsWith("/api/v1/health/"))) {
            return true;
        }

        // Endpoint de usuarios de demostración (controlado por propiedad)
        if ("GET".equalsIgnoreCase(method) && uri.equals("/api/seguridad/usuarios/acceso-demostracion")) {
            return true;
        }

        // Verificación pública de declaraciones juradas por UUID
        if ("GET".equalsIgnoreCase(method)
                && uri.startsWith("/api/trazabilidad/declaraciones-juradas/verificar/")) {
            return true;
        }

        return false;
    }

    private void responderUnauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(JSON_UNAUTHORIZED);
    }

    private Integer extraerEntero(Object raw) {
        if (raw instanceof Number n) {
            return n.intValue();
        }
        if (raw instanceof String s && !s.isBlank()) {
            try {
                return Integer.valueOf(s.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
