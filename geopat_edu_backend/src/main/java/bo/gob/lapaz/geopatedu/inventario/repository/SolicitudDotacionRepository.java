package bo.gob.lapaz.geopatedu.inventario.repository;

import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudDotacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SolicitudDotacionRepository extends JpaRepository<SolicitudDotacion, Integer> {

    List<SolicitudDotacion> findByUnidadEducativa_IdUeOrderByFechaSolicitudDesc(Integer idUe);

    List<SolicitudDotacion> findByEstadoFlujoOrderByFechaSolicitudAsc(Integer estadoFlujo);

    List<SolicitudDotacion> findAllByOrderByFechaSolicitudDesc();

    boolean existsByCatalogoBien_IdCatalogoAndEstadoFlujoIn(Integer idCatalogo, List<Integer> estadosFlujo);

    List<SolicitudDotacion> findByNumeroActaAsignacionStartingWith(String prefijo);

    boolean existsByNumeroActaAsignacion(String numeroActaAsignacion);
}
