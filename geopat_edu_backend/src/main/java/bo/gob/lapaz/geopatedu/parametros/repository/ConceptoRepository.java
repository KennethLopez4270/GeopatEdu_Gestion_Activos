package bo.gob.lapaz.geopatedu.parametros.repository;

import bo.gob.lapaz.geopatedu.parametros.entity.Concepto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConceptoRepository extends JpaRepository<Concepto, Integer> {

    List<Concepto> findByGrupoIdAndMarcaBajaFalseOrderByCodigoAsc(Integer grupoId);

    @Query("SELECT COALESCE(MAX(c.codigo), 0) FROM Concepto c WHERE c.grupoId = :grupoId")
    Integer findMaxCodigoByGrupoId(@Param("grupoId") Integer grupoId);

    boolean existsByGrupoIdAndDescripcionIgnoreCaseAndMarcaBajaFalse(Integer grupoId, String descripcion);

    boolean existsByGrupoIdAndDescripcionIgnoreCaseAndConceptoIdNotAndMarcaBajaFalse(
            Integer grupoId, String descripcion, Integer conceptoId);
}
