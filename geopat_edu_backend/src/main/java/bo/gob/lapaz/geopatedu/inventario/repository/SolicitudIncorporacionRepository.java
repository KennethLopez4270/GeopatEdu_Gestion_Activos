package bo.gob.lapaz.geopatedu.inventario.repository;

import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudIncorporacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SolicitudIncorporacionRepository extends JpaRepository<SolicitudIncorporacion, Integer> {

    List<SolicitudIncorporacion> findByUnidadEducativa_IdUeOrderByFechaRegistroDesc(Integer idUe);

    List<SolicitudIncorporacion> findByEstadoTramiteOrderByFechaRegistroAsc(Integer estadoTramite);

    List<SolicitudIncorporacion> findAllByOrderByFechaRegistroDesc();

    List<SolicitudIncorporacion> findByUsuarioDirectorOrderByFechaRegistroDesc(Integer usuarioDirector);
}
