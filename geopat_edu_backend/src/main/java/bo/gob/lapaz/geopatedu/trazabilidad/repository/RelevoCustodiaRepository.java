package bo.gob.lapaz.geopatedu.trazabilidad.repository;

import bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RelevoCustodiaRepository extends JpaRepository<RelevoCustodia, Integer> {

    interface ActaRelevoResumen {
        Integer getIdRelevo();
        Integer getIdUe();
        String getNombreColegio();
        String getEstadoRelevo();
        LocalDateTime getFechaInicioProceso();
        LocalDateTime getFechaResolucionAprobacion();
        String getSalienteNombres();
        String getSalienteApellidos();
        String getEntranteNombres();
        String getEntranteApellidos();
        boolean getTienePdfFirmado();
    }

    @Query("""
        SELECT r.idRelevo AS idRelevo,
               ue.idUe AS idUe,
               ue.nombreColegio AS nombreColegio,
               r.estadoRelevo AS estadoRelevo,
               r.fechaInicioProceso AS fechaInicioProceso,
               r.fechaResolucionAprobacion AS fechaResolucionAprobacion,
               sal.nombres AS salienteNombres,
               sal.apellidos AS salienteApellidos,
               ent.nombres AS entranteNombres,
               ent.apellidos AS entranteApellidos,
               CASE WHEN r.documentoActa IS NOT NULL THEN true ELSE false END AS tienePdfFirmado
        FROM RelevoCustodia r
        LEFT JOIN r.unidadEducativa ue
        LEFT JOIN r.directorSaliente sal
        LEFT JOIN r.directorEntrante ent
        ORDER BY COALESCE(r.fechaResolucionAprobacion, r.fechaInicioProceso) DESC
    """)
    List<ActaRelevoResumen> findResumenesActasRelevo();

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
