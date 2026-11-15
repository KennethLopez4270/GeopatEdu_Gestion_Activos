package bo.gob.lapaz.geopatedu.trazabilidad.repository;

import bo.gob.lapaz.geopatedu.trazabilidad.entity.EvidenciaDigital;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EvidenciaDigitalRepository extends JpaRepository<EvidenciaDigital, Integer> {

    List<EvidenciaDigital> findByHistorialMovimiento_IdMovimiento(Integer idMovimiento);

    boolean existsByHistorialMovimiento_IdMovimiento(Integer idMovimiento);
}
