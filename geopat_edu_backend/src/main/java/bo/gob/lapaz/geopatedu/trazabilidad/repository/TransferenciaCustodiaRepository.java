package bo.gob.lapaz.geopatedu.trazabilidad.repository;

import bo.gob.lapaz.geopatedu.trazabilidad.entity.TransferenciaCustodia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TransferenciaCustodiaRepository extends JpaRepository<TransferenciaCustodia, Integer> {

    interface ActaTransferenciaResumen {
        Integer getIdTransferencia();
        String getCodigoActa();
        LocalDateTime getFechaCreacion();
        LocalDateTime getFechaSubidaActa();
        Integer getIdUeOrigen();
        String getNombreUeOrigen();
        Integer getIdUeDestino();
        String getNombreUeDestino();
        String getDirectorOrigenNombres();
        String getDirectorOrigenApellidos();
        String getDirectorDestinoNombres();
        String getDirectorDestinoApellidos();
        Integer getTotalActivos();
        String getEstadoActa();
        boolean getTienePdfFirmado();
    }

    @Query("""
        SELECT t.idTransferencia AS idTransferencia,
               t.codigoActa AS codigoActa,
               t.fechaCreacion AS fechaCreacion,
               t.fechaSubidaActa AS fechaSubidaActa,
               orig.idUe AS idUeOrigen,
               orig.nombreColegio AS nombreUeOrigen,
               dest.idUe AS idUeDestino,
               dest.nombreColegio AS nombreUeDestino,
               dOrig.nombres AS directorOrigenNombres,
               dOrig.apellidos AS directorOrigenApellidos,
               dDest.nombres AS directorDestinoNombres,
               dDest.apellidos AS directorDestinoApellidos,
               t.totalActivos AS totalActivos,
               t.estadoActa AS estadoActa,
               CASE WHEN t.actaFirmadaPdf IS NOT NULL THEN true ELSE false END AS tienePdfFirmado
        FROM TransferenciaCustodia t
        LEFT JOIN t.ueOrigen orig
        LEFT JOIN t.ueDestino dest
        LEFT JOIN t.directorOrigen dOrig
        LEFT JOIN t.directorDestino dDest
        WHERE t.marcaBaja = false
        ORDER BY t.fechaCreacion DESC
    """)
    List<ActaTransferenciaResumen> findResumenesActasTransferencia();

    List<TransferenciaCustodia> findByMarcaBajaFalseOrderByFechaCreacionDesc();

    List<TransferenciaCustodia> findByMarcaBajaFalseAndUeOrigen_IdUeOrMarcaBajaFalseAndUeDestino_IdUeOrderByFechaCreacionDesc(
            Integer idUeOrigen, Integer idUeDestino);

    long countByCodigoActaStartingWith(String prefijo);

    boolean existsByCodigoActa(String codigoActa);
}
