package bo.gob.lapaz.geopatedu.trazabilidad.repository;

import bo.gob.lapaz.geopatedu.trazabilidad.entity.DocumentoAdjuntoTramite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DocumentoAdjuntoTramiteRepository extends JpaRepository<DocumentoAdjuntoTramite, Long> {

    List<DocumentoAdjuntoTramite> findByHistorialMovimiento_IdMovimientoAndMarcaBajaFalseOrderByFechaSubidaAsc(Integer idMovimiento);

    List<DocumentoAdjuntoTramite> findBySolicitudIncorporacion_IdSolicitudIncAndMarcaBajaFalseOrderByFechaSubidaAsc(Integer idSolicitudInc);

    long countByHistorialMovimiento_IdMovimientoAndMarcaBajaFalse(Integer idMovimiento);

    long countBySolicitudIncorporacion_IdSolicitudIncAndMarcaBajaFalse(Integer idSolicitudInc);
}
