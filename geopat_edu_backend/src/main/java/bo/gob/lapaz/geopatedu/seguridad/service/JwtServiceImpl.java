package bo.gob.lapaz.geopatedu.seguridad.service;

import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Slf4j
@Service
public class JwtServiceImpl implements JwtService {

    private final SecretKey secretKey;
    private final long expirationMs;

    public JwtServiceImpl(
            @Value("${geopatedu.security.jwt.secret:ClaveSecretaInstitucionalGAMLPGeopatEdu2026SeguridadPatrimonial256Bits}") String secret,
            @Value("${geopatedu.security.jwt.expiration-ms:28800000}") long expirationMs) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    @Override
    public String generarToken(Usuario usuario) {
        log.info("Generando token JWT para CI: {} (ID: {})", usuario.getCarnetIdentidad(), usuario.getIdUsuario());
        Date ahora = new Date();
        Date fechaExpiracion = new Date(ahora.getTime() + this.expirationMs);

        var builder = Jwts.builder()
                .subject(usuario.getCarnetIdentidad())
                .claim("idUsuario", usuario.getIdUsuario())
                .claim("rol", usuario.getRol())
                .claim("nombres", usuario.getNombres())
                .claim("apellidos", usuario.getApellidos())
                .issuedAt(ahora)
                .expiration(fechaExpiracion)
                .signWith(this.secretKey);

        if (usuario.getUnidadEducativa() != null && usuario.getUnidadEducativa().getIdUe() != null) {
            builder.claim("idUe", usuario.getUnidadEducativa().getIdUe());
        }

        String token = builder.compact();
        log.info("Token JWT generado exitosamente con vigencia hasta: {}", fechaExpiracion);
        return token;
    }

    @Override
    public boolean validarToken(String token) {
        if (token == null || token.isBlank()) {
            log.warn("Token JWT nulo o en blanco");
            return false;
        }
        try {
            Claims claims = extraerClaims(token);
            boolean vigente = claims.getExpiration() != null && claims.getExpiration().after(new Date());
            if (!vigente) {
                log.warn("Token JWT expirado para subject: {}", claims.getSubject());
                return false;
            }
            log.info("Token JWT validado exitosamente para subject: {}", claims.getSubject());
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("Token JWT inválido: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public Claims extraerClaims(String token) {
        return Jwts.parser()
                .verifyWith(this.secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}

