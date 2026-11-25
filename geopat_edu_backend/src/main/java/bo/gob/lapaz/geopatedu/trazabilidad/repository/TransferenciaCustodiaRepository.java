package bo.gob.lapaz.geopatedu.trazabilidad.repository;

import bo.gob.lapaz.geopatedu.trazabilidad.entity.TransferenciaCustodia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TransferenciaCustodiaRepository extends JpaRepository<TransferenciaCustodia, Integer> {

    List<TransferenciaCustodia> findByMarcaBajaFalseOrderByFechaCreacionDesc();

    List<TransferenciaCustodia> findByMarcaBajaFalseAndUeOrigen_IdUeOrMarcaBajaFalseAndUeDestino_IdUeOrderByFechaCreacionDesc(
            Integer idUeOrigen, Integer idUeDestino);

    long countByCodigoActaStartingWith(String prefijo);

    boolean existsByCodigoActa(String codigoActa);
}
