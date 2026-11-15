package bo.gob.lapaz.geopatedu.seguridad.repository;

import bo.gob.lapaz.geopatedu.seguridad.entity.BitacoraAuditoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BitacoraAuditoriaRepository extends JpaRepository<BitacoraAuditoria, Integer> {

    List<BitacoraAuditoria> findAllByOrderByFechaHoraDesc();

    List<BitacoraAuditoria> findByIdUsuarioOrderByFechaHoraDesc(Integer idUsuario);

    Optional<BitacoraAuditoria> findByCodigoUuidRespaldo(String codigoUuidRespaldo);
}
