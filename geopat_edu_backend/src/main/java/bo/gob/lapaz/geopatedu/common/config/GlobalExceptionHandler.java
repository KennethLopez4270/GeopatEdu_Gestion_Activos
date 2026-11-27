package bo.gob.lapaz.geopatedu.common.config;

import bo.gob.lapaz.geopatedu.common.exception.AccessDeniedException;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private ResponseEntity<Map<String, Object>> construirRespuesta(int status, String error, String mensaje) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", status);
        body.put("error", error);
        body.put("mensaje", mensaje);
        return ResponseEntity.status(status).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationExceptions(MethodArgumentNotValidException ex) {
        String mensaje = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        if (mensaje == null || mensaje.isBlank()) {
            mensaje = "Datos de entrada inválidos";
        }
        log.warn("Validación de entrada fallida: {}", mensaje);
        return construirRespuesta(HttpStatus.BAD_REQUEST.value(), "Bad Request", mensaje);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleHttpMessageNotReadable(HttpMessageNotReadableException ex) {
        log.warn("Cuerpo JSON inválido o ilegible: {}", ex.getMessage());
        return construirRespuesta(
                HttpStatus.BAD_REQUEST.value(),
                "Bad Request",
                "El formato de los datos enviados en la solicitud es inválido.");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> handleMissingRequestParameter(MissingServletRequestParameterException ex) {
        log.warn("Parámetro obligatorio faltante: {}", ex.getParameterName());
        return construirRespuesta(
                HttpStatus.BAD_REQUEST.value(),
                "Bad Request",
                "Falta el parámetro obligatorio: " + ex.getParameterName());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleMethodArgumentTypeMismatch(MethodArgumentTypeMismatchException ex) {
        log.warn("Tipo de parámetro inválido para '{}': {}", ex.getName(), ex.getValue());
        return construirRespuesta(
                HttpStatus.BAD_REQUEST.value(),
                "Bad Request",
                "Tipo de dato inválido para el parámetro: " + ex.getName());
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<Map<String, Object>> handleMissingRequestPart(MissingServletRequestPartException ex) {
        log.warn("Parte multipart obligatoria faltante: {}", ex.getRequestPartName());
        return construirRespuesta(
                HttpStatus.BAD_REQUEST.value(),
                "Bad Request",
                "Falta el archivo o parte obligatoria en la solicitud: " + ex.getRequestPartName());
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleEntityNotFoundException(EntityNotFoundException ex) {
        log.warn("Recurso no encontrado: {}", ex.getMessage());
        return construirRespuesta(HttpStatus.NOT_FOUND.value(), "Not Found", ex.getMessage());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNoResourceFound(NoResourceFoundException ex) {
        log.warn("Ruta o recurso no encontrado: {}", ex.getResourcePath());
        return construirRespuesta(
                HttpStatus.NOT_FOUND.value(),
                "Not Found",
                "El recurso o endpoint solicitado no existe.");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        log.warn("Método HTTP no soportado: {}", ex.getMethod());
        return construirRespuesta(
                HttpStatus.METHOD_NOT_ALLOWED.value(),
                "Method Not Allowed",
                "Método HTTP no permitido para este endpoint: " + ex.getMethod());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgumentException(IllegalArgumentException ex) {
        log.warn("Petición rechazada por argumento inválido: {}", ex.getMessage());
        return construirRespuesta(HttpStatus.BAD_REQUEST.value(), "Bad Request", ex.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalStateException(IllegalStateException ex) {
        log.warn("Petición rechazada por estado ilegal: {}", ex.getMessage());
        return construirRespuesta(HttpStatus.BAD_REQUEST.value(), "Bad Request", ex.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        log.warn("Conflicto de integridad de datos en base de datos: {}", ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : ex.getMessage());
        return construirRespuesta(
                HttpStatus.CONFLICT.value(),
                "Conflict",
                "Conflicto de integridad de datos. Verifique que no existan registros duplicados o referencias activas.");
    }

    @ExceptionHandler({SecurityException.class, AccessDeniedException.class, java.nio.file.AccessDeniedException.class})
    public ResponseEntity<Map<String, Object>> handleSecurityException(Exception ex) {
        log.warn("Petición rechazada por permisos insuficientes: {}", ex.getMessage());
        return construirRespuesta(HttpStatus.FORBIDDEN.value(), "Forbidden", ex.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> handleMaxUploadSizeExceeded(MaxUploadSizeExceededException ex) {
        log.warn("Archivo excede el límite permitido: {}", ex.getMessage());
        return construirRespuesta(
                413,
                "Payload Too Large",
                "El archivo excede el tamaño máximo permitido de 15 MB.");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleResponseStatusException(ResponseStatusException ex) {
        int code = ex.getStatusCode().value();
        HttpStatus resolved = HttpStatus.resolve(code);
        String errorText = resolved != null ? resolved.getReasonPhrase() : ex.getStatusCode().toString();
        String mensaje = ex.getReason() != null ? ex.getReason() : errorText;
        log.warn("Petición rechazada con estado {}: {}", code, mensaje);
        return construirRespuesta(code, errorText, mensaje);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {
        log.error("Error interno no controlado en el servidor", ex);
        return construirRespuesta(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Internal Server Error",
                "Error interno del servidor. Intente nuevamente.");
    }
}
