package bo.gob.lapaz.geopatedu.migracion.repository;

import bo.gob.lapaz.geopatedu.migracion.entity.ActivoHistorico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ActivoHistoricoRepository extends JpaRepository<ActivoHistorico, Integer> {

    Optional<ActivoHistorico> findByRegistroHistoricoActivo_IdHistoricoActivo(Integer idHistoricoActivo);

    Optional<ActivoHistorico> findByActivoFijo_IdActivo(Integer idActivo);

    boolean existsByRegistroHistoricoActivo_IdHistoricoActivo(Integer idHistoricoActivo);
}
