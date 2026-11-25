package bo.gob.lapaz.geopatedu.trazabilidad.repository;

import bo.gob.lapaz.geopatedu.trazabilidad.entity.DocumentoAdjuntoTramite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentoAdjuntoTramiteRepository extends JpaRepository<DocumentoAdjuntoTramite, Long> {

    /**
     * Proyección liviana de SOLO METADATOS (sin columna BYTEA archivo_bytes) para listados en lote.
     */
    interface DocumentoAdjuntoResumen {
        Long getIdAdjunto();
        Integer getIdMovimiento();
        String getNombreArchivo();
        String getContentType();
        Long getTamanoBytes();
        String getHashSha256();
        LocalDateTime getFechaSubida();
        Integer getUsuarioSubidaId();
    }

    List<DocumentoAdjuntoTramite> findByHistorialMovimiento_IdMovimientoAndMarcaBajaFalseOrderByFechaSubidaAsc(Integer idMovimiento);

    List<DocumentoAdjuntoTramite> findBySolicitudIncorporacion_IdSolicitudIncAndMarcaBajaFalseOrderByFechaSubidaAsc(Integer idSolicitudInc);

    long countByHistorialMovimiento_IdMovimientoAndMarcaBajaFalse(Integer idMovimiento);

    long countBySolicitudIncorporacion_IdSolicitudIncAndMarcaBajaFalse(Integer idSolicitudInc);

    boolean existsByHistorialMovimiento_IdMovimientoAndMarcaBajaFalseAndContentTypeIgnoreCase(
            Integer idMovimiento, String contentType);

    Optional<DocumentoAdjuntoTramite> findFirstByHistorialMovimiento_IdMovimientoAndMarcaBajaFalseAndContentTypeIgnoreCaseOrderByFechaSubidaAscIdAdjuntoAsc(
            Integer idMovimiento, String contentType);

    @Query("""
            SELECT d.idAdjunto AS idAdjunto,
                   d.historialMovimiento.idMovimiento AS idMovimiento,
                   d.nombreArchivo AS nombreArchivo,
                   d.contentType AS contentType,
                   d.tamanoBytes AS tamanoBytes,
                   d.hashSha256 AS hashSha256,
                   d.fechaSubida AS fechaSubida,
                   u.idUsuario AS usuarioSubidaId
            FROM DocumentoAdjuntoTramite d
            LEFT JOIN d.usuarioSubida u
            WHERE d.historialMovimiento.idMovimiento IN :ids
              AND d.marcaBaja = false
            ORDER BY d.fechaSubida ASC, d.idAdjunto ASC
            """)
    List<DocumentoAdjuntoResumen> findResumenesActivosByMovimientoIds(@Param("ids") Collection<Integer> ids);
}
