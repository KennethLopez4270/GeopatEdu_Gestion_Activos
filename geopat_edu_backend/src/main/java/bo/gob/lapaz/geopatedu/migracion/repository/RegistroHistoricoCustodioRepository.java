package bo.gob.lapaz.geopatedu.migracion.repository;

import bo.gob.lapaz.geopatedu.migracion.entity.RegistroHistoricoCustodio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RegistroHistoricoCustodioRepository extends JpaRepository<RegistroHistoricoCustodio, Integer> {

    List<RegistroHistoricoCustodio> findByCodigoSieOrderByFechaCargaSistemaDesc(String codigoSie);

    List<RegistroHistoricoCustodio> findAllByOrderByFechaCargaSistemaDesc();

    List<RegistroHistoricoCustodio> findByEstadoLoteOrderByFechaCargaSistemaDesc(Integer estadoLote);
}
