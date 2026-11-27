package bo.gob.lapaz.geopatedu.infraestructura.repository;

import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UnidadEducativaRepository extends JpaRepository<UnidadEducativa, Integer> {

    List<UnidadEducativa> findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(Integer idSieInfraestructura);

    List<UnidadEducativa> findByMarcaBajaFalseOrderByNombreColegioAsc();

    Optional<UnidadEducativa> findByCodigoSieAcademico(String codigoSieAcademico);

    Optional<UnidadEducativa> findByCodigoSieAcademicoIgnoreCase(String codigoSieAcademico);

    Optional<UnidadEducativa> findByCodigoSieAcademicoAndIdUeNot(String codigoSieAcademico, Integer idUe);

    Optional<UnidadEducativa> findByCodigoSieAcademicoIgnoreCaseAndIdUeNot(String codigoSieAcademico, Integer idUe);

    Optional<UnidadEducativa> findByCodigoSieAcademicoAndMarcaBajaFalse(String codigoSieAcademico);

    Optional<UnidadEducativa> findByCodigoSieAcademicoIgnoreCaseAndMarcaBajaFalse(String codigoSieAcademico);

    Optional<UnidadEducativa> findByCodigoSieAcademicoAndIdUeNotAndMarcaBajaFalse(String codigoSieAcademico, Integer idUe);

    Optional<UnidadEducativa> findByUsuarioDirectorTitularActualAndMarcaBajaFalse(Integer idUsuario);

    boolean existsByUsuarioDirectorTitularActualAndMarcaBajaFalse(Integer idUsuario);

    boolean existsByUsuarioDirectorTitularActualAndIdUeNotAndMarcaBajaFalse(Integer idUsuario, Integer idUe);
}
