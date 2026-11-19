package bo.gob.lapaz.geopatedu.common.config;

import bo.gob.lapaz.geopatedu.common.exception.AccessDeniedException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("SecurityException devuelve HTTP 403 Forbidden")
    void testSecurityExceptionDevuelve403() {
        SecurityException ex = new SecurityException("Permisos insuficientes para el recurso");
        ResponseEntity<Map<String, Object>> resp = handler.handleSecurityException(ex);

        assertEquals(HttpStatus.FORBIDDEN, resp.getStatusCode());
        assertNotNull(resp.getBody());
        assertEquals(403, resp.getBody().get("status"));
        assertEquals("Forbidden", resp.getBody().get("error"));
        assertEquals("Permisos insuficientes para el recurso", resp.getBody().get("mensaje"));
    }

    @Test
    @DisplayName("AccessDeniedException personalizada devuelve HTTP 403 Forbidden")
    void testAccessDeniedExceptionDevuelve403() {
        AccessDeniedException ex = new AccessDeniedException("Acceso denegado: solo directores titulares");
        ResponseEntity<Map<String, Object>> resp = handler.handleSecurityException(ex);

        assertEquals(HttpStatus.FORBIDDEN, resp.getStatusCode());
        assertNotNull(resp.getBody());
        assertEquals(403, resp.getBody().get("status"));
        assertEquals("Forbidden", resp.getBody().get("error"));
        assertEquals("Acceso denegado: solo directores titulares", resp.getBody().get("mensaje"));
    }

    @Test
    @DisplayName("java.nio.file.AccessDeniedException devuelve HTTP 403 Forbidden")
    void testNioAccessDeniedExceptionDevuelve403() {
        java.nio.file.AccessDeniedException ex = new java.nio.file.AccessDeniedException("/data/expediente.pdf");
        ResponseEntity<Map<String, Object>> resp = handler.handleSecurityException(ex);

        assertEquals(HttpStatus.FORBIDDEN, resp.getStatusCode());
        assertNotNull(resp.getBody());
        assertEquals(403, resp.getBody().get("status"));
        assertEquals("Forbidden", resp.getBody().get("error"));
    }
}
