package bo.gob.lapaz.geopatedu.parametros.repository;

import bo.gob.lapaz.geopatedu.parametros.entity.Concepto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConceptoRepository extends JpaRepository<Concepto, Integer> {

    List<Concepto> findByGrupoIdAndMarcaBajaFalseOrderByCodigoAsc(Integer grupoId);
}
