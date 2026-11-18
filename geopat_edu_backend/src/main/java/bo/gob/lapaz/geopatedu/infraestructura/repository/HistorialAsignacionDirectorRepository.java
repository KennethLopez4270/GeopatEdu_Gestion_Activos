package bo.gob.lapaz.geopatedu.infraestructura.repository;

import bo.gob.lapaz.geopatedu.infraestructura.entity.HistorialAsignacionDirector;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HistorialAsignacionDirectorRepository extends JpaRepository<HistorialAsignacionDirector, Integer> {

    List<HistorialAsignacionDirector> findAllByOrderByFechaAsignacionDesc();

    List<HistorialAsignacionDirector> findByUnidadEducativa_IdUeOrderByFechaAsignacionDesc(Integer idUe);

    List<HistorialAsignacionDirector> findByGestionOrderByFechaAsignacionDesc(Integer gestion);
}
