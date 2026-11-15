package bo.gob.lapaz.geopatedu.infraestructura.repository;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Subalcaldia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SubalcaldiaRepository extends JpaRepository<Subalcaldia, Integer> {

    List<Subalcaldia> findAllByOrderByNombreSubalcaldiaAsc();
}
