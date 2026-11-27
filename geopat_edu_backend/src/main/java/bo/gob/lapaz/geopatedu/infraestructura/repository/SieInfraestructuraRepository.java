package bo.gob.lapaz.geopatedu.infraestructura.repository;

import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SieInfraestructuraRepository extends JpaRepository<SieInfraestructura, Integer> {

    Optional<SieInfraestructura> findByCodigoSieInfraestructura(String codigoSieInfraestructura);

    Optional<SieInfraestructura> findByCodigoSieInfraestructuraIgnoreCase(String codigoSieInfraestructura);

    Optional<SieInfraestructura> findByCodigoSieInfraestructuraAndIdSieInfraestructuraNot(String codigoSieInfraestructura, Integer idSieInfraestructura);

    Optional<SieInfraestructura> findByCodigoSieInfraestructuraIgnoreCaseAndIdSieInfraestructuraNot(String codigoSieInfraestructura, Integer idSieInfraestructura);

    Optional<SieInfraestructura> findByCodigoSieInfraestructuraAndMarcaBajaFalse(String codigoSieInfraestructura);

    Optional<SieInfraestructura> findByCodigoSieInfraestructuraAndIdSieInfraestructuraNotAndMarcaBajaFalse(String codigoSieInfraestructura, Integer idSieInfraestructura);

    List<SieInfraestructura> findByMarcaBajaFalseOrderByNombreEdificioAsc();

    List<SieInfraestructura> findByDistritoMunicipal_IdDistritoAndMarcaBajaFalse(Integer idDistrito);
}
