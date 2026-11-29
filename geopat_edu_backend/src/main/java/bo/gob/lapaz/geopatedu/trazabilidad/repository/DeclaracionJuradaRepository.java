package bo.gob.lapaz.geopatedu.trazabilidad.repository;

import bo.gob.lapaz.geopatedu.trazabilidad.entity.DeclaracionJurada;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface DeclaracionJuradaRepository extends JpaRepository<DeclaracionJurada, Integer> {

    interface ActaDeclaracionResumen {
        Integer getIdDeclaracion();
        String getCodigoVerificacionUuid();
        Integer getGestion();
        Integer getEstadoDeclaracion();
        Boolean getEstaSellado();
        LocalDateTime getFechaFirmaDigital();
        LocalDateTime getFechaSellado();
        Integer getTotalActivosValidados();
        Integer getIdUe();
        String getNombreColegio();
        String getCodigoSie();
        Integer getUsuarioDirector();
        boolean getTienePdfFirmado();
    }

    @Query("""
        SELECT d.idDeclaracion AS idDeclaracion,
               d.codigoVerificacionUuid AS codigoVerificacionUuid,
               d.gestion AS gestion,
               d.estadoDeclaracion AS estadoDeclaracion,
               d.estaSellado AS estaSellado,
               d.fechaFirmaDigital AS fechaFirmaDigital,
               d.fechaSellado AS fechaSellado,
               d.totalActivosValidados AS totalActivosValidados,
               ue.idUe AS idUe,
               ue.nombreColegio AS nombreColegio,
               ue.codigoSieAcademico AS codigoSie,
               d.usuarioDirector AS usuarioDirector,
               CASE WHEN d.documentoSellado IS NOT NULL THEN true ELSE false END AS tienePdfFirmado
        FROM DeclaracionJurada d
        LEFT JOIN d.unidadEducativa ue
        ORDER BY COALESCE(d.fechaSellado, d.fechaFirmaDigital) DESC
    """)
    List<ActaDeclaracionResumen> findResumenesActasDeclaracion();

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
