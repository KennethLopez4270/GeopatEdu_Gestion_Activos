package bo.gob.lapaz.geopatedu.migracion.repository;

import bo.gob.lapaz.geopatedu.migracion.entity.RegistroHistoricoActivo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RegistroHistoricoActivoRepository extends JpaRepository<RegistroHistoricoActivo, Integer> {

    List<RegistroHistoricoActivo> findByRegistroHistoricoCustodio_IdHistoricoCustodio(Integer idHistoricoCustodio);
}
