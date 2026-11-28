package bo.gob.lapaz.geopatedu.infraestructura.repository;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AmbienteRepository extends JpaRepository<Ambiente, Integer> {

    List<Ambiente> findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByNombreAmbienteAsc(Integer idSieInfraestructura);

    List<Ambiente> findByMarcaBajaFalseOrderByNombreAmbienteAsc();

    List<Ambiente> findBySieInfraestructura_IdSieInfraestructuraAndNivelEscolarAndMarcaBajaFalse(Integer idSieInfraestructura, Integer nivelEscolar);

    boolean existsBySieInfraestructura_IdSieInfraestructuraAndNombreAmbienteIgnoreCaseAndMarcaBajaFalse(
            Integer idSieInfraestructura, String nombreAmbiente);

    boolean existsBySieInfraestructura_IdSieInfraestructuraAndNombreAmbienteIgnoreCaseAndMarcaBajaFalseAndIdAmbienteNot(
            Integer idSieInfraestructura, String nombreAmbiente, Integer idAmbiente);

    @Query("""
        SELECT a FROM Ambiente a
        LEFT JOIN a.unidadEducativa ue
        WHERE a.marcaBaja = false
          AND (
            (a.tipoUso = 2 AND ue IS NULL)
            OR (a.tipoUso = 1 AND ue.idUe = :idUe)
          )
        ORDER BY a.nombreAmbiente ASC
    """)
    List<Ambiente> findAmbientesVisiblesPorUeDirecta(@Param("idUe") Integer idUe);

    @Query("""
        SELECT a FROM Ambiente a
        LEFT JOIN a.unidadEducativa ue
        WHERE a.sieInfraestructura.idSieInfraestructura = :idSieInfraestructura
          AND a.marcaBaja = false
          AND (
            (a.tipoUso = 2 AND ue IS NULL)
            OR (a.tipoUso = 1 AND ue.idUe = :idUe)
          )
        ORDER BY a.nombreAmbiente ASC
    """)
    List<Ambiente> findAmbientesVisiblesPorUnidadEducativa(
            @Param("idSieInfraestructura") Integer idSieInfraestructura,
            @Param("idUe") Integer idUe
    );
}
