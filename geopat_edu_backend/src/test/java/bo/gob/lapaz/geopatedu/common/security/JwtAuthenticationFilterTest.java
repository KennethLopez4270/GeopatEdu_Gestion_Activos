package bo.gob.lapaz.geopatedu.common.security;

import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private FilterChain filterChain;

    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        filter = new JwtAuthenticationFilter(jwtService, usuarioRepository);
    }

    @Test
    @DisplayName("Petición sin token a ruta protegida retorna 401 JSON y bloquea la cadena")
    void sinTokenEnRutaProtegida_Retorna401Json() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/inventario/activos");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        assertEquals(401, response.getStatus());
        String body = response.getContentAsString();
        assertTrue(body.contains("\"status\":401"));
        assertTrue(body.contains("\"error\":\"Unauthorized\""));
        assertTrue(body.contains("Sesión inválida o expirada"));
        verify(filterChain, never()).doFilter(request, response);
    }

    @Test
    @DisplayName("Token válido de usuario activo (marcaBaja=false) pasa el filtro y popula atributos de operador")
    void tokenValidoDeUsuarioActivo_PasaCadenaYPopulaAtributos() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/inventario/activos");
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token.valido.activo");
        MockHttpServletResponse response = new MockHttpServletResponse();

        Claims claims = mock(Claims.class);
        when(claims.get("idUsuario")).thenReturn(15);

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(7);

        Usuario activo = new Usuario();
        activo.setIdUsuario(15);
        activo.setRol(4);
        activo.setUnidadEducativa(ue);
        activo.setMarcaBaja(false);

        when(jwtService.validarToken("token.valido.activo")).thenReturn(true);
        when(jwtService.extraerClaims("token.valido.activo")).thenReturn(claims);
        when(usuarioRepository.findById(15)).thenReturn(Optional.of(activo));

        filter.doFilter(request, response, filterChain);

        assertEquals(200, response.getStatus());
        assertEquals(15, request.getAttribute(OperadorAutenticadoResolver.ATTR_ID_USUARIO));
        assertEquals(4, request.getAttribute(OperadorAutenticadoResolver.ATTR_ROL));
        assertEquals(7, request.getAttribute(OperadorAutenticadoResolver.ATTR_ID_UE));
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("Token válido de usuario dado de baja lógica (marcaBaja=true) es rechazado con 401")
    void tokenValidoDeUsuarioDadoDeBaja_Retorna401() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/inventario/activos");
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token.usuario.baja");
        MockHttpServletResponse response = new MockHttpServletResponse();

        Claims claims = mock(Claims.class);
        when(claims.get("idUsuario")).thenReturn(22);

        Usuario inactivo = new Usuario();
        inactivo.setIdUsuario(22);
        inactivo.setRol(4);
        inactivo.setMarcaBaja(true);

        when(jwtService.validarToken("token.usuario.baja")).thenReturn(true);
        when(jwtService.extraerClaims("token.usuario.baja")).thenReturn(claims);
        when(usuarioRepository.findById(22)).thenReturn(Optional.of(inactivo));

        filter.doFilter(request, response, filterChain);

        assertEquals(401, response.getStatus());
        assertTrue(response.getContentAsString().contains("\"status\":401"));
        verify(filterChain, never()).doFilter(request, response);
    }

    @Test
    @DisplayName("Token inválido o expirado es rechazado con 401")
    void tokenInvalidoOExpirado_Retorna401() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/inventario/dotaciones");
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token.expirado");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtService.validarToken("token.expirado")).thenReturn(false);

        filter.doFilter(request, response, filterChain);

        assertEquals(401, response.getStatus());
        verify(filterChain, never()).doFilter(request, response);
    }

    @Test
    @DisplayName("Rutas públicas explícitas y preflight OPTIONS pasan sin token")
    void rutasPublicasYOptions_PasanSinToken() throws Exception {
        String[][] casosPublicos = {
                {"OPTIONS", "/api/inventario/activos"},
                {"POST", "/api/seguridad/usuarios/login"},
                {"GET", "/api/v1/health"},
                {"GET", "/api/health"},
                {"GET", "/api/seguridad/usuarios/acceso-demostracion"},
                {"GET", "/api/trazabilidad/declaraciones-juradas/verificar/123e4567-e89b-12d3-a456-426614174000"}
        };

        for (String[] caso : casosPublicos) {
            MockHttpServletRequest req = new MockHttpServletRequest(caso[0], caso[1]);
            MockHttpServletResponse res = new MockHttpServletResponse();
            FilterChain chain = mock(FilterChain.class);

            filter.doFilter(req, res, chain);

            verify(chain).doFilter(req, res);
            assertEquals(200, res.getStatus(), "Ruta pública debería pasar: " + caso[0] + " " + caso[1]);
        }
    }

    @Test
    @DisplayName("Usuario desvinculado (unidadEducativa=null en BD) recibe idUe=null aunque el JWT viejo trajera idUe=5")
    void usuarioDesvinculadoEnBd_NoHeredaIdUeViejoDelJwt() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/inventario/activos");
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token.desvinculado");
        MockHttpServletResponse response = new MockHttpServletResponse();

        Claims claims = mock(Claims.class);
        when(claims.get("idUsuario")).thenReturn(51);

        Usuario desvinculado = new Usuario();
        desvinculado.setIdUsuario(51);
        desvinculado.setRol(5);
        desvinculado.setUnidadEducativa(null); // Desvinculado en BD
        desvinculado.setMarcaBaja(false);

        when(jwtService.validarToken("token.desvinculado")).thenReturn(true);
        when(jwtService.extraerClaims("token.desvinculado")).thenReturn(claims);
        when(usuarioRepository.findById(51)).thenReturn(Optional.of(desvinculado));

        filter.doFilter(request, response, filterChain);

        assertEquals(200, response.getStatus());
        assertEquals(51, request.getAttribute(OperadorAutenticadoResolver.ATTR_ID_USUARIO));
        assertEquals(5, request.getAttribute(OperadorAutenticadoResolver.ATTR_ROL));
        assertNull(request.getAttribute(OperadorAutenticadoResolver.ATTR_ID_UE));
        verify(filterChain).doFilter(request, response);
    }
}
