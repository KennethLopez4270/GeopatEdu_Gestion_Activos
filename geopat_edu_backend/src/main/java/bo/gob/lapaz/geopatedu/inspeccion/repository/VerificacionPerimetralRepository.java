package bo.gob.lapaz.geopatedu.inspeccion.repository;

import bo.gob.lapaz.geopatedu.inspeccion.entity.VerificacionPerimetral;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface VerificacionPerimetralRepository extends JpaRepository<VerificacionPerimetral, Integer> {

    Optional<VerificacionPerimetral> findFirstByActivo_IdActivoOrderByFechaVerificacionDesc(Integer idActivo);

    Optional<VerificacionPerimetral> findFirstByActivo_IdActivoAndUsuarioVerificador_IdUsuarioAndSieInfraestructura_IdSieInfraestructuraAndFechaVerificacionAfterOrderByFechaVerificacionDesc(
            Integer idActivo,
            Integer idUsuarioVerificador,
            Integer idSieInfraestructura,
            java.time.LocalDateTime fechaDesde);

    List<VerificacionPerimetral> findByActivo_IdActivoInOrderByFechaVerificacionDesc(Collection<Integer> idsActivos);

    List<VerificacionPerimetral> findTop50BySieInfraestructura_IdSieInfraestructuraOrderByFechaVerificacionDesc(
            Integer idSieInfraestructura);

    List<VerificacionPerimetral> findTop50ByAmbienteEscaneado_IdAmbienteOrderByFechaVerificacionDesc(
            Integer idAmbiente);

    List<VerificacionPerimetral> findTop50ByUnidadEducativaContexto_IdUeOrderByFechaVerificacionDesc(
            Integer idUe);

    List<VerificacionPerimetral> findByPerteneceUeFalseOrderByFechaVerificacionDesc();

    /**
     * Consulta integral del historial de verificaciones perimetrales de un activo
     * con LEFT JOIN FETCH para evitar consultas N+1 sobre verificador, ambientes,
     * predio SIE y unidad educativa de contexto.
     */
    @Query("SELECT v FROM VerificacionPerimetral v "
            + "LEFT JOIN FETCH v.usuarioVerificador "
            + "LEFT JOIN FETCH v.ambienteEscaneado "
            + "LEFT JOIN FETCH v.ambienteRegistrado "
            + "LEFT JOIN FETCH v.sieInfraestructura "
            + "LEFT JOIN FETCH v.unidadEducativaContexto "
            + "WHERE v.activo.idActivo = :idActivo "
            + "ORDER BY v.fechaVerificacion DESC")
    List<VerificacionPerimetral> findHistorialCompletoByActivoId(@Param("idActivo") Integer idActivo);

    /**
     * Evaluación espacial geodésica real en PostGIS (SRID 4326 -> geography) con tolerancia de 25 metros.
     * Orden estricto de ST_MakePoint(longitud, latitud).
     * Retorna una fila con [dentro_perimetro (Boolean), distancia_metros (Double)].
     */
    @Query(value = """
            SELECT
                ST_DWithin(
                    ST_GeomFromText(s.area_poligono_gps, 4326)::geography,
                    ST_SetSRID(ST_MakePoint(:longitud, :latitud), 4326)::geography,
                    25.0
                ) AS dentro_perimetro,
                ST_Distance(
                    ST_GeomFromText(s.area_poligono_gps, 4326)::geography,
                    ST_SetSRID(ST_MakePoint(:longitud, :latitud), 4326)::geography
                ) AS distancia_metros
            FROM sie_infraestructura s
            WHERE s.id_sie_infraestructura = :idSieInfraestructura
              AND s.area_poligono_gps IS NOT NULL
              AND TRIM(s.area_poligono_gps) <> ''
            """, nativeQuery = true)
    List<Object[]> evaluarPerimetroPostGis(
            @Param("idSieInfraestructura") Integer idSieInfraestructura,
            @Param("longitud") Double longitud,
            @Param("latitud") Double latitud);
}
