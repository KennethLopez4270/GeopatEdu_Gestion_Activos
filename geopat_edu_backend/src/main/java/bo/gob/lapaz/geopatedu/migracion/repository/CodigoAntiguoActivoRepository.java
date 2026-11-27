package bo.gob.lapaz.geopatedu.migracion.repository;

import bo.gob.lapaz.geopatedu.migracion.entity.CodigoAntiguoActivo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface CodigoAntiguoActivoRepository extends JpaRepository<CodigoAntiguoActivo, Integer> {

    List<CodigoAntiguoActivo> findByRegistroHistoricoActivo_IdHistoricoActivo(Integer idHistoricoActivo);

    List<CodigoAntiguoActivo> findByRegistroHistoricoActivo_IdHistoricoActivoIn(Collection<Integer> idsHistoricos);

    List<CodigoAntiguoActivo> findByValorCodigoContainingIgnoreCase(String valorCodigo);

    boolean existsByTipoCodigoAndValorCodigoIgnoreCase(Integer tipoCodigo, String valorCodigo);

    boolean existsByTipoCodigoAndValorCodigoIgnoreCaseAndRegistroHistoricoActivo_RegistroHistoricoCustodio_EstadoLoteNot(
            Integer tipoCodigo, String valorCodigo, Integer estadoLoteExcluido);

    boolean existsByTipoCodigoAndValorCodigoIgnoreCaseAndRegistroHistoricoActivo_IdHistoricoActivoNot(
            Integer tipoCodigo, String valorCodigo, Integer idHistoricoActivo);

    boolean existsByTipoCodigoAndValorCodigoIgnoreCaseAndRegistroHistoricoActivo_IdHistoricoActivoNotAndRegistroHistoricoActivo_RegistroHistoricoCustodio_EstadoLoteNot(
            Integer tipoCodigo, String valorCodigo, Integer idHistoricoActivo, Integer estadoLoteExcluido);
}
