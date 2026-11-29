package bo.gob.lapaz.geopatedu.trazabilidad.repository;

import bo.gob.lapaz.geopatedu.trazabilidad.entity.DeclaracionJurada;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeclaracionJuradaRepository extends JpaRepository<DeclaracionJurada, Integer> {

    Optional<DeclaracionJurada> findByCodigoVerificacionUuid(String codigoVerificacionUuid);

    List<DeclaracionJurada> findBySieInfraestructura_IdSieInfraestructuraOrderByFechaFirmaDigitalDesc(Integer idSieInfraestructura);

    List<DeclaracionJurada> findBySieInfraestructura_IdSieInfraestructuraAndEstaSelladoTrueOrderByFechaSelladoDesc(Integer idSieInfraestructura);

    List<DeclaracionJurada> findByUsuarioDirectorOrderByFechaFirmaDigitalDesc(Integer usuarioDirector);

    List<DeclaracionJurada> findAllByOrderByFechaFirmaDigitalDesc();

    List<DeclaracionJurada> findByUnidadEducativa_IdUeOrderByFechaFirmaDigitalDesc(Integer idUe);

    Optional<DeclaracionJurada> findFirstByUnidadEducativa_IdUeAndGestion(Integer idUe, Integer gestion);

    List<DeclaracionJurada> findByUnidadEducativa_IdUeAndGestion(Integer idUe, Integer gestion);

    List<DeclaracionJurada> findBySieInfraestructura_IdSieInfraestructuraAndGestion(Integer idSieInfraestructura, Integer gestion);

    List<DeclaracionJurada> findByGestionOrderByFechaFirmaDigitalDesc(Integer gestion);
}
