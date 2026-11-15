package bo.gob.lapaz.geopatedu.infraestructura.repository;

import bo.gob.lapaz.geopatedu.infraestructura.entity.DistritoMunicipal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DistritoMunicipalRepository extends JpaRepository<DistritoMunicipal, Integer> {

    List<DistritoMunicipal> findBySubalcaldia_IdSubalcaldiaOrderByNumeroDistritoAsc(Integer idSubalcaldia);
}
