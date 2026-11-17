package bo.gob.lapaz.geopatedu.trazabilidad.repository;

import bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RelevoCustodiaRepository extends JpaRepository<RelevoCustodia, Integer> {

    List<RelevoCustodia> findAllByOrderByFechaInicioProcesoDesc();

    List<RelevoCustodia> findByUnidadEducativa_IdUeOrderByFechaInicioProcesoDesc(Integer idUe);

    @Query("SELECT r FROM RelevoCustodia r WHERE r.directorSaliente.idUsuario = :idUsuario OR r.directorEntrante.idUsuario = :idUsuario ORDER BY r.fechaInicioProceso DESC")
    List<RelevoCustodia> findByUsuarioParticipante(@Param("idUsuario") Integer idUsuario);

    boolean existsByUnidadEducativa_IdUeAndEstadoRelevoIn(Integer idUe, Collection<String> estados);

    boolean existsByDirectorEntrante_IdUsuarioAndEstadoRelevoIn(Integer idUsuario, Collection<String> estados);

    boolean existsByDirectorSaliente_IdUsuarioAndEstadoRelevoIn(Integer idUsuario, Collection<String> estados);

    boolean existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(Integer idUe, Integer idUsuario, Collection<String> estados);

    Optional<RelevoCustodia> findFirstByUnidadEducativa_IdUeAndEstadoRelevoInOrderByFechaInicioProcesoDesc(Integer idUe, Collection<String> estados);

    Optional<RelevoCustodia> findFirstByDirectorSaliente_IdUsuarioAndEstadoRelevoIn(Integer idUsuario, Collection<String> estados);

    Optional<RelevoCustodia> findFirstByDirectorEntrante_IdUsuarioAndEstadoRelevoIn(Integer idUsuario, Collection<String> estados);

    Optional<RelevoCustodia> findFirstByDirectorSaliente_IdUsuarioAndUnidadEducativa_IdUeAndEstadoRelevoIn(Integer idUsuario, Integer idUe, Collection<String> estados);
}
