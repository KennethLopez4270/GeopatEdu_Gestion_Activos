package bo.gob.lapaz.geopatedu.common.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    @DisplayName("DataIntegrityViolationException retorna 409 Conflict sin filtrar detalles SQL")
    void dataIntegrityViolation_Retorna409SinExponerSql() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "ERROR: duplicate key value violates unique constraint \"uk_usuarios_ci\" Detail: Key (carnet_identidad)=(1234567) already exists.");

        ResponseEntity<Map<String, Object>> resp = handler.handleDataIntegrityViolation(ex);

        assertEquals(HttpStatus.CONFLICT, resp.getStatusCode());
        assertNotNull(resp.getBody());
        assertEquals(409, resp.getBody().get("status"));
        assertEquals("Conflict", resp.getBody().get("error"));
        String mensaje = String.valueOf(resp.getBody().get("mensaje"));
        assertFalse(mensaje.contains("duplicate key"));
        assertFalse(mensaje.contains("uk_usuarios_ci"));
        assertFalse(mensaje.contains("carnet_identidad"));
        assertTrue(mensaje.toLowerCase().contains("integridad") || mensaje.toLowerCase().contains("conflicto"));
    }

    @Test
    @DisplayName("HttpMessageNotReadableException retorna 400 Bad Request en español")
    void httpMessageNotReadable_Retorna400EnEspanol() {
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException(
                "JSON parse error: Unexpected character", mock(HttpInputMessage.class));

        ResponseEntity<Map<String, Object>> resp = handler.handleHttpMessageNotReadable(ex);

        assertEquals(HttpStatus.BAD_REQUEST, resp.getStatusCode());
        assertNotNull(resp.getBody());
        assertEquals(400, resp.getBody().get("status"));
        assertTrue(String.valueOf(resp.getBody().get("mensaje")).toLowerCase().contains("formato"));
    }

    @Test
    @DisplayName("MaxUploadSizeExceededException retorna 413 Payload Too Large en español")
    void maxUploadSizeExceeded_Retorna413EnEspanol() {
        MaxUploadSizeExceededException ex = new MaxUploadSizeExceededException(15L * 1024 * 1024);

        ResponseEntity<Map<String, Object>> resp = handler.handleMaxUploadSizeExceeded(ex);

        assertEquals(413, resp.getStatusCode().value());
        assertNotNull(resp.getBody());
        assertEquals(413, resp.getBody().get("status"));
        assertTrue(String.valueOf(resp.getBody().get("mensaje")).toLowerCase().contains("tamaño máximo"));
    }

    @Test
    @DisplayName("SecurityException retorna 403 Forbidden con mensaje claro")
    void securityException_Retorna403() {
        SecurityException ex = new SecurityException("Acceso denegado: exclusivo UBM");

        ResponseEntity<Map<String, Object>> resp = handler.handleSecurityException(ex);

        assertEquals(HttpStatus.FORBIDDEN, resp.getStatusCode());
        assertNotNull(resp.getBody());
        assertEquals(403, resp.getBody().get("status"));
        assertEquals("Acceso denegado: exclusivo UBM", resp.getBody().get("mensaje"));
    }

    @Test
    @DisplayName("Excepción genérica retorna 500 controlado en español sin filtrar stacktrace ni causa interna")
    void excepcionGenerica_Retorna500Controlado() {
        Exception ex = new RuntimeException("NullPointerException en JdbcTemplate secreto interno");

        ResponseEntity<Map<String, Object>> resp = handler.handleGenericException(ex);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, resp.getStatusCode());
        assertNotNull(resp.getBody());
        assertEquals(500, resp.getBody().get("status"));
        assertEquals("Error interno del servidor. Intente nuevamente.", resp.getBody().get("mensaje"));
        assertFalse(String.valueOf(resp.getBody().get("mensaje")).contains("JdbcTemplate"));
    }
}
