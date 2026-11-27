package bo.gob.lapaz.geopatedu.inventario.repository;

import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CatalogoBienRepository extends JpaRepository<CatalogoBien, Integer> {

    Optional<CatalogoBien> findByCodigoClasificadorAndMarcaBajaFalse(String codigoClasificador);

    Optional<CatalogoBien> findByCodigoClasificadorIgnoreCase(String codigoClasificador);

    boolean existsByCodigoClasificadorIgnoreCase(String codigoClasificador);

    boolean existsByCodigoClasificadorIgnoreCaseAndIdCatalogoNot(String codigoClasificador, Integer idCatalogo);

    boolean existsByNombreBienIgnoreCaseAndMarcaBajaFalse(String nombreBien);

    boolean existsByNombreBienIgnoreCaseAndMarcaBajaFalseAndIdCatalogoNot(String nombreBien, Integer idCatalogo);

    @Query("SELECT c FROM CatalogoBien c WHERE c.marcaBaja = false OR c.marcaBaja IS NULL ORDER BY c.codigoClasificador ASC")
    List<CatalogoBien> findCatalogoActivo();

    List<CatalogoBien> findAllByOrderByCodigoClasificadorAsc();

    List<CatalogoBien> findByMarcaBajaFalseOrderByNombreBienAsc();

    List<CatalogoBien> findByCategoriaAndMarcaBajaFalse(Integer categoria);

    long countByCategoriaAndMarcaBajaFalse(Integer categoria);
}
