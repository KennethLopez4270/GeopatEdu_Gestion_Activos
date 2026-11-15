package bo.gob.lapaz.geopatedu.seguridad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String TEST_SECRET = "ClaveSecretaInstitucionalGAMLPGeopatEdu2026SeguridadPatrimonial256Bits";
    private static final long TEST_EXPIRATION_MS = 3600000; // 1 hora

    private JwtServiceImpl jwtService;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        jwtService = new JwtServiceImpl(TEST_SECRET, TEST_EXPIRATION_MS);

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(10);
        ue.setNombreColegio("Colegio República de Francia");

        usuario = new Usuario();
        usuario.setIdUsuario(5);
        usuario.setCarnetIdentidad("8492019");
        usuario.setNombres("Carlos");
        usuario.setApellidos("Mamani Choque");
        usuario.setRol(1); // 1 = Admin UBM
        usuario.setUnidadEducativa(ue);
    }

    @Test
    void testGenerarTokenYExtraerClaims() {
        String token = jwtService.generarToken(usuario);

        assertNotNull(token);
        assertTrue(token.split("\\.").length == 3, "El token debe tener estructura header.payload.signature");

        Claims claims = jwtService.extraerClaims(token);
        assertEquals("8492019", claims.getSubject());
        assertEquals(5, claims.get("idUsuario", Integer.class));
        assertEquals(1, claims.get("rol", Integer.class));
        assertEquals("Carlos", claims.get("nombres", String.class));
        assertEquals("Mamani Choque", claims.get("apellidos", String.class));
        assertEquals(10, claims.get("idUe", Integer.class));
        assertNotNull(claims.getIssuedAt());
        assertNotNull(claims.getExpiration());
    }

    @Test
    void testGenerarTokenSinUnidadEducativa() {
        usuario.setUnidadEducativa(null);
        String token = jwtService.generarToken(usuario);

        assertNotNull(token);
        Claims claims = jwtService.extraerClaims(token);
        assertEquals("8492019", claims.getSubject());
        assertEquals(null, claims.get("idUe"));
    }

    @Test
    void testValidarTokenValido() {
        String token = jwtService.generarToken(usuario);
        boolean esValido = jwtService.validarToken(token);
        assertTrue(esValido, "El token recién generado debe ser válido");
    }

    @Test
    void testValidarTokenInvalido() {
        assertFalse(jwtService.validarToken(null));
        assertFalse(jwtService.validarToken(""));
        assertFalse(jwtService.validarToken("token.invalido.corrupto"));
    }

    @Test
    void testValidarTokenExpirado() {
        // Servicio con expiración inmediata negativa
        JwtServiceImpl expiredJwtService = new JwtServiceImpl(TEST_SECRET, -5000);
        String expiredToken = expiredJwtService.generarToken(usuario);

        boolean esValido = jwtService.validarToken(expiredToken);
        assertFalse(esValido, "Un token expirado debe ser rechazado como inválido");
    }
}

