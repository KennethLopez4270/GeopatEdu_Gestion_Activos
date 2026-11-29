package bo.gob.lapaz.geopatedu.inventario.repository;

import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudIncorporacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SolicitudIncorporacionRepository extends JpaRepository<SolicitudIncorporacion, Integer> {

    interface ActaIncorporacionResumen {
        Integer getIdSolicitudInc();
        Integer getIdUe();
        String getNombreColegio();
        Integer getUsuarioDirector();
        Integer getEstadoTramite();
        LocalDateTime getFechaRegistro();
        String getObservacion();
        Long getCantidadActivos();
        boolean getTienePdfFirmado();
    }

    @Query("""
        SELECT s.idSolicitudInc AS idSolicitudInc,
               ue.idUe AS idUe,
               ue.nombreColegio AS nombreColegio,
               s.usuarioDirector AS usuarioDirector,
               s.estadoTramite AS estadoTramite,
               s.fechaRegistro AS fechaRegistro,
               s.observacion AS observacion,
               (SELECT COUNT(d) FROM DetalleActivoIncorporacion d WHERE d.solicitudIncorporacion.idSolicitudInc = s.idSolicitudInc) AS cantidadActivos,
               CASE WHEN s.documentoActa IS NOT NULL THEN true ELSE false END AS tienePdfFirmado
        FROM SolicitudIncorporacion s
        LEFT JOIN s.unidadEducativa ue
        ORDER BY s.fechaRegistro DESC
    """)
    List<ActaIncorporacionResumen> findResumenesActasIncorporacion();

    List<SolicitudIncorporacion> findByUnidadEducativa_IdUeOrderByFechaRegistroDesc(Integer idUe);

    List<SolicitudIncorporacion> findByEstadoTramiteOrderByFechaRegistroAsc(Integer estadoTramite);

    List<SolicitudIncorporacion> findAllByOrderByFechaRegistroDesc();

    List<SolicitudIncorporacion> findByUsuarioDirectorOrderByFechaRegistroDesc(Integer usuarioDirector);
}
