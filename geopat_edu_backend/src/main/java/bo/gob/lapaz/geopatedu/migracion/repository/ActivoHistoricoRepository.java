package bo.gob.lapaz.geopatedu.migracion.repository;

import bo.gob.lapaz.geopatedu.migracion.entity.ActivoHistorico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ActivoHistoricoRepository extends JpaRepository<ActivoHistorico, Integer> {

    Optional<ActivoHistorico> findByRegistroHistoricoActivo_IdHistoricoActivo(Integer idHistoricoActivo);

    Optional<ActivoHistorico> findByActivoFijo_IdActivo(Integer idActivo);

    boolean existsByRegistroHistoricoActivo_IdHistoricoActivo(Integer idHistoricoActivo);

    @Query("""
        SELECT ah FROM ActivoHistorico ah
        LEFT JOIN FETCH ah.registroHistoricoActivo rha
        LEFT JOIN FETCH rha.registroHistoricoCustodio
        WHERE ah.activoFijo.idActivo IN :idsActivos
    """)
    List<ActivoHistorico> findByActivoFijo_IdActivoInConDetalle(@Param("idsActivos") Collection<Integer> idsActivos);
}
