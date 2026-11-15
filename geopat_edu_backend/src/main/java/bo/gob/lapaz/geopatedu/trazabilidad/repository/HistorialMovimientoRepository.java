package bo.gob.lapaz.geopatedu.trazabilidad.repository;

import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HistorialMovimientoRepository extends JpaRepository<HistorialMovimiento, Integer> {

    List<HistorialMovimiento> findByActivoFijo_IdActivoOrderByFechaHoraMovimientoDesc(Integer idActivo);

    List<HistorialMovimiento> findByEstadoMovimientoOrderByFechaHoraMovimientoAsc(Integer estadoMovimiento);

    List<HistorialMovimiento> findByEstaSelladoTrueOrderByFechaHoraMovimientoDesc();

    Optional<HistorialMovimiento> findByCodigoVerificacionUuid(String codigoVerificacionUuid);

    List<HistorialMovimiento> findByCodigoVerificacionUuidOrderByFechaHoraMovimientoDesc(String codigoVerificacionUuid);

    List<HistorialMovimiento> findByTipoMovimientoOrderByFechaHoraMovimientoDesc(Integer tipoMovimiento);

    List<HistorialMovimiento> findByTipoMovimientoInOrderByFechaHoraMovimientoDesc(List<Integer> tipos);

    @Query("""
        SELECT DISTINCT m FROM HistorialMovimiento m
        LEFT JOIN FETCH m.activoFijo a
        LEFT JOIN FETCH a.catalogoBien c
        LEFT JOIN FETCH m.ambienteOrigen orig
        LEFT JOIN FETCH m.ambienteDestino dest
        WHERE m.tipoMovimiento IN (1, 2)
          AND (
               orig.unidadEducativa.idUe = :idUe
               OR dest.unidadEducativa.idUe = :idUe
               OR a.ambiente.unidadEducativa.idUe = :idUe
               OR a.usuarioCustodio IN (SELECT u.idUsuario FROM Usuario u WHERE u.unidadEducativa.idUe = :idUe)
               OR m.usuarioEmisor IN (SELECT u.idUsuario FROM Usuario u WHERE u.unidadEducativa.idUe = :idUe)
          )
        ORDER BY m.fechaHoraMovimiento DESC
    """)
    List<HistorialMovimiento> findTrasladosPorUnidadEducativa(@Param("idUe") Integer idUe);

    @Query("""
        SELECT DISTINCT m FROM HistorialMovimiento m
        LEFT JOIN FETCH m.activoFijo a
        LEFT JOIN FETCH a.catalogoBien c
        LEFT JOIN FETCH a.ambiente amb
        LEFT JOIN FETCH amb.unidadEducativa ue
        LEFT JOIN FETCH m.ambienteOrigen orig
        LEFT JOIN FETCH m.ambienteDestino dest
        WHERE m.tipoMovimiento = 6 OR (m.tipoMovimiento = 3 AND m.usuarioReceptor IS NULL)
        ORDER BY m.fechaHoraMovimiento DESC
    """)
    List<HistorialMovimiento> findBajasYReportesDano();

    @Query("""
        SELECT DISTINCT m FROM HistorialMovimiento m
        LEFT JOIN FETCH m.activoFijo a
        LEFT JOIN FETCH a.catalogoBien c
        LEFT JOIN FETCH a.ambiente amb
        LEFT JOIN FETCH amb.unidadEducativa ue
        LEFT JOIN FETCH m.ambienteOrigen orig
        LEFT JOIN FETCH m.ambienteDestino dest
        WHERE (m.tipoMovimiento = 6 OR (m.tipoMovimiento = 3 AND m.usuarioReceptor IS NULL))
          AND (
               amb.unidadEducativa.idUe = :idUe
               OR orig.unidadEducativa.idUe = :idUe
               OR dest.unidadEducativa.idUe = :idUe
               OR (amb.tipoUso = 2 AND amb.sieInfraestructura.idSieInfraestructura IN (SELECT ue2.sieInfraestructura.idSieInfraestructura FROM UnidadEducativa ue2 WHERE ue2.idUe = :idUe))
               OR (orig.tipoUso = 2 AND orig.sieInfraestructura.idSieInfraestructura IN (SELECT ue3.sieInfraestructura.idSieInfraestructura FROM UnidadEducativa ue3 WHERE ue3.idUe = :idUe))
               OR a.usuarioCustodio IN (SELECT u.idUsuario FROM Usuario u WHERE u.unidadEducativa.idUe = :idUe)
               OR m.usuarioEmisor IN (SELECT u.idUsuario FROM Usuario u WHERE u.unidadEducativa.idUe = :idUe)
          )
        ORDER BY m.fechaHoraMovimiento DESC
    """)
    List<HistorialMovimiento> findBajasPorUnidadEducativa(@Param("idUe") Integer idUe);
}

