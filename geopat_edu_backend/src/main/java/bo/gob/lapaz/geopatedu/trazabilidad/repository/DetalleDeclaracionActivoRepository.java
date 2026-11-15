package bo.gob.lapaz.geopatedu.trazabilidad.repository;

import bo.gob.lapaz.geopatedu.trazabilidad.entity.DetalleDeclaracionActivo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DetalleDeclaracionActivoRepository extends JpaRepository<DetalleDeclaracionActivo, Integer> {

    List<DetalleDeclaracionActivo> findByDeclaracionJurada_IdDeclaracion(Integer idDeclaracion);
}
