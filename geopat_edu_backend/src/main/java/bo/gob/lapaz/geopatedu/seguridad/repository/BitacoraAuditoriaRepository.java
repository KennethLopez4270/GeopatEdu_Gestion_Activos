package bo.gob.lapaz.geopatedu.seguridad.repository;

import bo.gob.lapaz.geopatedu.seguridad.entity.BitacoraAuditoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BitacoraAuditoriaRepository extends JpaRepository<BitacoraAuditoria, Integer> {

    List<BitacoraAuditoria> findAllByOrderByFechaHoraDesc();

    List<BitacoraAuditoria> findByFechaHoraBetweenOrderByFechaHoraDesc(LocalDateTime fechaDesde, LocalDateTime fechaHasta);

    List<BitacoraAuditoria> findByFechaHoraGreaterThanEqualOrderByFechaHoraDesc(LocalDateTime fechaDesde);

    List<BitacoraAuditoria> findByFechaHoraLessThanEqualOrderByFechaHoraDesc(LocalDateTime fechaHasta);

    List<BitacoraAuditoria> findByIdUsuarioOrderByFechaHoraDesc(Integer idUsuario);

    Optional<BitacoraAuditoria> findByCodigoUuidRespaldo(String codigoUuidRespaldo);

    boolean existsByCodigoUuidRespaldo(String codigoUuidRespaldo);
}
