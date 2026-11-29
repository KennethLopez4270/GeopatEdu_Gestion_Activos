package bo.gob.lapaz.geopatedu.inventario.repository;

import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudDotacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SolicitudDotacionRepository extends JpaRepository<SolicitudDotacion, Integer> {

    interface ActaDotacionResumen {
        Integer getIdSolicitudDotacion();
        String getNumeroActaAsignacion();
        LocalDateTime getFechaSolicitud();
        LocalDateTime getFechaDictamen();
        LocalDateTime getFechaRecepcionDirector();
        Integer getEstadoFlujo();
        Integer getIdUe();
        String getNombreColegio();
        Integer getUsuarioSolicitante();
        Integer getUsuarioDirector();
        Integer getCantidad();
        boolean getTienePdfFirmado();
    }

    @Query("""
        SELECT s.idSolicitudDotacion AS idSolicitudDotacion,
               s.numeroActaAsignacion AS numeroActaAsignacion,
               s.fechaSolicitud AS fechaSolicitud,
               s.fechaDictamen AS fechaDictamen,
               s.fechaRecepcionDirector AS fechaRecepcionDirector,
               s.estadoFlujo AS estadoFlujo,
               ue.idUe AS idUe,
               ue.nombreColegio AS nombreColegio,
               s.usuarioSolicitante AS usuarioSolicitante,
               s.usuarioDirector AS usuarioDirector,
               s.cantidad AS cantidad,
               CASE WHEN s.actaFirmadaBase64 IS NOT NULL AND TRIM(s.actaFirmadaBase64) <> '' THEN true ELSE false END AS tienePdfFirmado
        FROM SolicitudDotacion s
        LEFT JOIN s.unidadEducativa ue
        WHERE s.estadoFlujo IN (3, 5, 6, 7) OR s.numeroActaAsignacion IS NOT NULL
        ORDER BY COALESCE(s.fechaDictamen, s.fechaSolicitud) DESC
    """)
    List<ActaDotacionResumen> findResumenesActasDotacion();

    List<SolicitudDotacion> findByUnidadEducativa_IdUeOrderByFechaSolicitudDesc(Integer idUe);

    List<SolicitudDotacion> findByEstadoFlujoOrderByFechaSolicitudAsc(Integer estadoFlujo);

    List<SolicitudDotacion> findAllByOrderByFechaSolicitudDesc();

    boolean existsByCatalogoBien_IdCatalogoAndEstadoFlujoIn(Integer idCatalogo, List<Integer> estadosFlujo);

    List<SolicitudDotacion> findByNumeroActaAsignacionStartingWith(String prefijo);

    boolean existsByNumeroActaAsignacion(String numeroActaAsignacion);
}
