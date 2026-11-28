package bo.gob.lapaz.geopatedu.inventario.repository;

import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ActivoFijoRepository extends JpaRepository<ActivoFijo, Integer> {

    Optional<ActivoFijo> findByCodigoPatrimonialAndMarcaBajaFalse(String codigoPatrimonial);

    Optional<ActivoFijo> findByCodigoPatrimonial(String codigoPatrimonial);

    boolean existsByCodigoPatrimonial(String codigoPatrimonial);

    List<ActivoFijo> findByMarcaBajaFalseOrderByFechaCreacionDesc();

    List<ActivoFijo> findAllByOrderByFechaCreacionDesc();

    List<ActivoFijo> findByAmbiente_IdAmbienteAndMarcaBajaFalse(Integer idAmbiente);

    long countByAmbiente_IdAmbienteAndMarcaBajaFalse(Integer idAmbiente);

    List<ActivoFijo> findByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalse(Integer idSieInfraestructura);

    List<ActivoFijo> findByAmbiente_SieInfraestructura_IdSieInfraestructura(Integer idSieInfraestructura);

    List<ActivoFijo> findByUsuarioCustodioAndMarcaBajaFalse(Integer usuarioCustodio);

    boolean existsByUsuarioCustodioAndMarcaBajaFalse(Integer usuarioCustodio);

    boolean existsByCatalogoBien_IdCatalogoAndMarcaBajaFalse(Integer idCatalogo);

    long countByAmbiente_SieInfraestructura_IdSieInfraestructuraAndEstadoFisicoNotAndMarcaBajaFalse(Integer idSieInfraestructura, Integer estadoFisicoIrreparable);

    long countByAmbiente_SieInfraestructura_IdSieInfraestructuraAndEsOperativoTrueAndMarcaBajaFalse(Integer idSieInfraestructura);

    long countByAmbiente_SieInfraestructura_IdSieInfraestructuraAndEsOperativoTrueAndMarcaBajaFalseAndCatalogoBien_Categoria(Integer idSieInfraestructura, Integer categoria);

    long countByAmbiente_SieInfraestructura_IdSieInfraestructuraAndEsOperativoTrueAndMarcaBajaFalseAndEstadoLegalAndCatalogoBien_Categoria(Integer idSieInfraestructura, Integer estadoLegal, Integer categoria);

    long countBySolicitudDotacion_IdSolicitudDotacion(Integer idSolicitudDotacion);

    long countBySolicitudDotacion_IdSolicitudDotacionAndMarcaBajaFalse(Integer idSolicitudDotacion);

    List<ActivoFijo> findBySolicitudDotacion_IdSolicitudDotacion(Integer idSolicitudDotacion);

    List<ActivoFijo> findBySolicitudDotacion_IdSolicitudDotacionAndMarcaBajaFalse(Integer idSolicitudDotacion);

    long countByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaTrue(Integer idSieInfraestructura);

    long countByTipoBaja(Integer tipoBaja);

    @org.springframework.data.jpa.repository.Query("""
        SELECT a FROM ActivoFijo a
        LEFT JOIN FETCH a.catalogoBien
        LEFT JOIN FETCH a.ambiente amb
        LEFT JOIN FETCH amb.unidadEducativa ue
        WHERE (ue.idUe = :idUe OR a.usuarioCustodio = :usuarioCustodio)
          AND a.marcaBaja = false
        ORDER BY a.codigoPatrimonial ASC
    """)
    List<ActivoFijo> findActivosPorUeOCustodio(@org.springframework.data.repository.query.Param("idUe") Integer idUe,
                                              @org.springframework.data.repository.query.Param("usuarioCustodio") Integer usuarioCustodio);

    @org.springframework.data.jpa.repository.Query("""
        SELECT a FROM ActivoFijo a
        LEFT JOIN FETCH a.catalogoBien
        LEFT JOIN FETCH a.ambiente amb
        LEFT JOIN FETCH amb.unidadEducativa ue
        LEFT JOIN FETCH amb.sieInfraestructura sie
        WHERE sie.idSieInfraestructura = :idSie
        ORDER BY a.codigoPatrimonial ASC
    """)
    List<ActivoFijo> findActivosPorInfraestructuraConAmbiente(@org.springframework.data.repository.query.Param("idSie") Integer idSie);

    @org.springframework.data.jpa.repository.Query("""
        SELECT a FROM ActivoFijo a
        LEFT JOIN FETCH a.catalogoBien
        LEFT JOIN FETCH a.ambiente amb
        LEFT JOIN FETCH amb.unidadEducativa ue
        LEFT JOIN FETCH amb.sieInfraestructura sie
        WHERE sie.idSieInfraestructura = :idSie
          AND (amb.tipoUso = 2 OR ue IS NULL)
          AND a.marcaBaja = false
        ORDER BY a.codigoPatrimonial ASC
    """)
    List<ActivoFijo> findActivosCompartidosPorInfraestructura(@org.springframework.data.repository.query.Param("idSie") Integer idSie);

    @org.springframework.data.jpa.repository.Query("""
        SELECT a FROM ActivoFijo a
        LEFT JOIN FETCH a.catalogoBien
        LEFT JOIN FETCH a.ambiente amb
        LEFT JOIN FETCH amb.unidadEducativa ue
        LEFT JOIN FETCH amb.sieInfraestructura sie
        WHERE ue.idUe = :idUe
          AND (amb.tipoUso = 1 OR amb.tipoUso IS NULL)
          AND a.marcaBaja = false
        ORDER BY a.codigoPatrimonial ASC
    """)
    List<ActivoFijo> findActivosExclusivosPorUe(@org.springframework.data.repository.query.Param("idUe") Integer idUe);

    @org.springframework.data.jpa.repository.Query("""
        SELECT COUNT(a) FROM ActivoFijo a
        LEFT JOIN a.ambiente amb
        LEFT JOIN amb.unidadEducativa ue
        LEFT JOIN amb.sieInfraestructura sie
        WHERE a.usuarioCustodio = :usuarioCustodio
          AND a.marcaBaja = false
          AND (
            ue.idUe = :idUe
            OR (
              sie.idSieInfraestructura = (
                SELECT u.sieInfraestructura.idSieInfraestructura
                FROM UnidadEducativa u
                WHERE u.idUe = :idUe
              )
              AND (amb.tipoUso = 2 OR ue IS NULL)
            )
          )
    """)
    long contarActivosCustodioEnUe(@org.springframework.data.repository.query.Param("usuarioCustodio") Integer usuarioCustodio,
                                  @org.springframework.data.repository.query.Param("idUe") Integer idUe);

    @org.springframework.data.jpa.repository.Query("""
        SELECT a FROM ActivoFijo a
        LEFT JOIN FETCH a.catalogoBien
        LEFT JOIN FETCH a.ambiente amb
        LEFT JOIN FETCH amb.unidadEducativa ue
        LEFT JOIN FETCH amb.sieInfraestructura sie
        WHERE (:idUe IS NULL OR ue.idUe = :idUe)
        ORDER BY a.codigoPatrimonial ASC
    """)
    List<ActivoFijo> findActivosParaReporte(@org.springframework.data.repository.query.Param("idUe") Integer idUe);

    @org.springframework.data.jpa.repository.Query("""
        SELECT a FROM ActivoFijo a
        LEFT JOIN FETCH a.catalogoBien
        LEFT JOIN FETCH a.ambiente amb
        LEFT JOIN FETCH amb.unidadEducativa ue
        LEFT JOIN FETCH amb.sieInfraestructura sie
        LEFT JOIN FETCH sie.distritoMunicipal dm
        LEFT JOIN FETCH dm.subalcaldia
        LEFT JOIN FETCH a.solicitudDotacion
        WHERE a.usuarioCustodio = :idUsuario
          AND a.marcaBaja = false
        ORDER BY a.codigoPatrimonial ASC
    """)
    List<ActivoFijo> findActivosVigentesPorCustodioConDetalle(@org.springframework.data.repository.query.Param("idUsuario") Integer idUsuario);

    @org.springframework.data.jpa.repository.Query("""
        SELECT a.usuarioCustodio, COUNT(a)
        FROM ActivoFijo a
        WHERE a.marcaBaja = false
        GROUP BY a.usuarioCustodio
    """)
    List<Object[]> contarActivosVigentesAgrupadosPorCustodio();
}
