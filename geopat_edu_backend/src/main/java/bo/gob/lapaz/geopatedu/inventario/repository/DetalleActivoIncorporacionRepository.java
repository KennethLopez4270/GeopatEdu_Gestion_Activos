package bo.gob.lapaz.geopatedu.inventario.repository;

import bo.gob.lapaz.geopatedu.inventario.entity.DetalleActivoIncorporacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DetalleActivoIncorporacionRepository extends JpaRepository<DetalleActivoIncorporacion, Integer> {

    List<DetalleActivoIncorporacion> findBySolicitudIncorporacion_IdSolicitudInc(Integer idSolicitudInc);
}
