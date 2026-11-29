package bo.gob.lapaz.geopatedu.trazabilidad.repository;

import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface HistorialMovimientoRepository extends JpaRepository<HistorialMovimiento, Integer> {

    interface ActaBajaResumen {
        Integer getIdMovimiento();
        String getNroResolucionRespaldo();
        String getCodigoVerificacionUuid();
        Integer getEstadoMovimiento();
        Boolean getEstaSellado();
        LocalDateTime getFechaHoraMovimiento();
        LocalDateTime getFechaAutorizacion();
        Integer getUsuarioEmisor();
        Integer getUsuarioAutorizador();
        Integer getIdUeActivo();
        String getNombreUeActivo();
        Integer getIdUeOrigen();
        String getNombreUeOrigen();
        boolean getTienePdfFirmado();
    }

    @Query("""
        SELECT m.idMovimiento AS idMovimiento,
               m.nroResolucionRespaldo AS nroResolucionRespaldo,
               m.codigoVerificacionUuid AS codigoVerificacionUuid,
               m.estadoMovimiento AS estadoMovimiento,
               m.estaSellado AS estaSellado,
               m.fechaHoraMovimiento AS fechaHoraMovimiento,
               m.fechaAutorizacion AS fechaAutorizacion,
               m.usuarioEmisor AS usuarioEmisor,
               m.usuarioAutorizador AS usuarioAutorizador,
               ueAmb.idUe AS idUeActivo,
               ueAmb.nombreColegio AS nombreUeActivo,
               ueOrig.idUe AS idUeOrigen,
               ueOrig.nombreColegio AS nombreUeOrigen,
               CASE WHEN m.documentoRespaldoSellado IS NOT NULL THEN true ELSE false END AS tienePdfFirmado
        FROM HistorialMovimiento m
        LEFT JOIN m.activoFijo a
        LEFT JOIN a.ambiente amb
        LEFT JOIN amb.unidadEducativa ueAmb
        LEFT JOIN m.ambienteOrigen orig
        LEFT JOIN orig.unidadEducativa ueOrig
        WHERE (m.tipoMovimiento = 6 OR (m.tipoMovimiento = 3 AND m.usuarioReceptor IS NULL))
          AND (m.estadoMovimiento IN (4, 5, 8, 9) OR m.estaSellado = true OR m.documentoRespaldoSellado IS NOT NULL)
        ORDER BY COALESCE(m.fechaAutorizacion, m.fechaHoraMovimiento) DESC
    """)
    List<ActaBajaResumen> findResumenesActasBaja();

    List<HistorialMovimiento> findByActivoFijo_IdActivoOrderByFechaHoraMovimientoDesc(Integer idActivo);

    List<HistorialMovimiento> findByEstadoMovimientoOrderByFechaHoraMovimientoAsc(Integer estadoMovimiento);

    List<HistorialMovimiento> findByEstaSelladoTrueOrderByFechaHoraMovimientoDesc();

    Optional<HistorialMovimiento> findByCodigoVerificacionUuid(String codigoVerificacionUuid);

    List<HistorialMovimiento> findByCodigoVerificacionUuidOrderByFechaHoraMovimientoDesc(String codigoVerificacionUuid);

    List<HistorialMovimiento> findByTipoMovimientoOrderByFechaHoraMovimientoDesc(Integer tipoMovimiento);

    List<HistorialMovimiento> findByTipoMovimientoInOrderByFechaHoraMovimientoDesc(List<Integer> tipos);

    List<HistorialMovimiento> findByIdTransferenciaOrderByIdMovimientoAsc(Integer idTransferencia);

    List<HistorialMovimiento> findByActivoFijo_IdActivoInAndTipoMovimientoInOrderByFechaHoraMovimientoDesc(
            java.util.Collection<Integer> idsActivos, java.util.Collection<Integer> tiposMovimiento);

    List<HistorialMovimiento> findByTipoMovimientoAndNroResolucionRespaldoEndingWithOrderByIdMovimientoAsc(
            Integer tipoMovimiento, String sufijoResolucion);

    @Query("""
        SELECT DISTINCT m FROM HistorialMovimiento m
        LEFT JOIN FETCH m.activoFijo a
        LEFT JOIN FETCH a.catalogoBien c
        LEFT JOIN FETCH a.ambiente amb
        LEFT JOIN FETCH amb.unidadEducativa ambUe
        LEFT JOIN FETCH m.ambienteOrigen orig
        LEFT JOIN FETCH orig.unidadEducativa origUe
        LEFT JOIN FETCH m.ambienteDestino dest
        LEFT JOIN FETCH dest.unidadEducativa destUe
        WHERE m.tipoMovimiento = 2
          AND (
               origUe.idUe = :idUe
               OR destUe.idUe = :idUe
               OR ambUe.idUe = :idUe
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
        LEFT JOIN FETCH amb.sieInfraestructura ambSie
        LEFT JOIN FETCH m.ambienteOrigen orig
        LEFT JOIN FETCH orig.unidadEducativa origUe
        LEFT JOIN FETCH orig.sieInfraestructura origSie
        LEFT JOIN FETCH m.ambienteDestino dest
        LEFT JOIN FETCH dest.unidadEducativa destUe
        WHERE (m.tipoMovimiento = 6 OR (m.tipoMovimiento = 3 AND m.usuarioReceptor IS NULL))
          AND (
               ue.idUe = :idUe
               OR origUe.idUe = :idUe
               OR destUe.idUe = :idUe
               OR (amb.tipoUso = 2 AND ambSie.idSieInfraestructura IN (SELECT ue2.sieInfraestructura.idSieInfraestructura FROM UnidadEducativa ue2 WHERE ue2.idUe = :idUe))
               OR (orig.tipoUso = 2 AND origSie.idSieInfraestructura IN (SELECT ue3.sieInfraestructura.idSieInfraestructura FROM UnidadEducativa ue3 WHERE ue3.idUe = :idUe))
               OR a.usuarioCustodio IN (SELECT u.idUsuario FROM Usuario u WHERE u.unidadEducativa.idUe = :idUe)
               OR m.usuarioEmisor IN (SELECT u.idUsuario FROM Usuario u WHERE u.unidadEducativa.idUe = :idUe)
          )
        ORDER BY m.fechaHoraMovimiento DESC
    """)
    List<HistorialMovimiento> findBajasPorUnidadEducativa(@Param("idUe") Integer idUe);

    /**
     * Determina si un activo cuenta con un trámite de baja patrimonial en curso (abierto).
     *
     * Tipos de movimiento considerados:
     * - tipoMovimiento = 6: Solicitud de Baja formal / Reporte de Daño patrimonial.
     * - tipoMovimiento = 3 con usuarioReceptor IS NULL: Bajas históricas registradas sin custodio receptor.
     *
     * Estados de movimiento activos:
     * - estadoMovimiento = 1: Reportado / Pendiente visto bueno directivo.
     * - estadoMovimiento = 3: Pendiente dictamen y resolución administrativa UBM.
     * - estadoMovimiento = 5: Observado por UBM (en ciclo de subsanación directiva; el activo continúa congelado).
     *
     * Se excluyen desenlaces concluidos:
     * - estadoMovimiento = 4: Baja aprobada definitivamente por UBM (marcaBaja = true).
     * - estadoMovimiento = 6: Baja rechazada definitivamente por UBM (activo restaurado a estadoLegal = 1).
     *
     * Asimismo, ningún otro movimiento (tipo 1: Asignación, tipo 2: Traslado, tipo 3 con receptor: Traspaso/Relevo,
     * tipo 4: Inspección GPS, tipo 5: Reasignación Masiva, tipo 7: Mantenimiento, tipo 8: Inspección Física,
     * tipo 9: Transferencia Predio) puede confundirse ni cumplir esta condición.
     */
    @Query("""
        SELECT CASE WHEN COUNT(m) > 0 THEN true ELSE false END
        FROM HistorialMovimiento m
        WHERE m.activoFijo.idActivo = :idActivo
          AND (m.tipoMovimiento = 6 OR (m.tipoMovimiento = 3 AND m.usuarioReceptor IS NULL))
          AND m.estadoMovimiento IN (1, 3, 5, 8, 9)
    """)
    boolean existeTramiteBajaAbierto(@Param("idActivo") Integer idActivo);

    /**
     * Obtiene los IDs de activos que cuentan con un trámite de baja patrimonial abierto
     * dentro de una lista dada de activos evaluados en procesos de relevo de custodia.
     */
    @Query("""
        SELECT DISTINCT m.activoFijo.idActivo
        FROM HistorialMovimiento m
        WHERE m.activoFijo.idActivo IN :idsActivos
          AND (m.tipoMovimiento = 6 OR (m.tipoMovimiento = 3 AND m.usuarioReceptor IS NULL))
          AND m.estadoMovimiento IN (1, 3, 5, 8, 9)
    """)
    List<Integer> findIdsActivosConTramiteBajaAbierto(@Param("idsActivos") List<Integer> idsActivos);

    /**
     * Determina si existen trámites abiertos (estados 1, 2, 3, 5, 8 o 9) que referencien al ambiente
     * como origen o destino, para impedir su baja lógica mientras existan trámites en curso.
     */
    @Query("""
        SELECT CASE WHEN COUNT(m) > 0 THEN true ELSE false END
        FROM HistorialMovimiento m
        WHERE m.estadoMovimiento IN (1, 2, 3, 5, 8, 9)
          AND (m.ambienteOrigen.idAmbiente = :idAmbiente OR m.ambienteDestino.idAmbiente = :idAmbiente)
    """)
    boolean existsTramiteAbiertoPorAmbiente(@Param("idAmbiente") Integer idAmbiente);

    @Query("""
        SELECT m.nroResolucionRespaldo
        FROM HistorialMovimiento m
        WHERE m.nroResolucionRespaldo IS NOT NULL
          AND m.nroResolucionRespaldo LIKE CONCAT(:prefijo, '%')
    """)
    List<String> findNrosResolucionConPrefijo(@Param("prefijo") String prefijo);
}

