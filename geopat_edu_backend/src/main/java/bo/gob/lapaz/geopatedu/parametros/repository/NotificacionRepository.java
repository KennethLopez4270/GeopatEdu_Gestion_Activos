package bo.gob.lapaz.geopatedu.parametros.repository;

import bo.gob.lapaz.geopatedu.parametros.entity.Notificacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface NotificacionRepository extends JpaRepository<Notificacion, Integer> {

    List<Notificacion> findByUsuarioDestinoAndLeidoFalseOrderByFechaEmisionDesc(Integer usuarioDestino);

    List<Notificacion> findByRolDestinoAndLeidoFalseOrderByFechaEmisionDesc(Integer rolDestino);

    long countByUsuarioDestinoAndLeidoFalse(Integer usuarioDestino);

    long countByUsuarioDestinoIsNullAndRolDestinoAndLeidoFalse(Integer rolDestino);

    boolean existsByUsuarioDestinoAndTituloAlertaAndMensajeAlertaContainingAndFechaEmisionAfter(
            Integer usuarioDestino,
            String tituloAlerta,
            String fragmentoMensaje,
            LocalDateTime desde);

    boolean existsByUsuarioDestinoIsNullAndRolDestinoAndTituloAlertaAndMensajeAlertaContainingAndFechaEmisionAfter(
            Integer rolDestino,
            String tituloAlerta,
            String fragmentoMensaje,
            LocalDateTime desde);

    @Query("""
        SELECT n FROM Notificacion n
        WHERE n.leido = false
          AND (
              n.usuarioDestino = :usuarioDestino
              OR (n.usuarioDestino IS NULL AND n.rolDestino = :rolDestino)
          )
        ORDER BY n.fechaEmision DESC
    """)
    List<Notificacion> findAlertasParaUsuarioYRol(@Param("usuarioDestino") Integer usuarioDestino,
                                                 @Param("rolDestino") Integer rolDestino);

    @Query("""
        SELECT COUNT(n) FROM Notificacion n
        WHERE n.leido = false
          AND (
              n.usuarioDestino = :usuarioDestino
              OR (n.usuarioDestino IS NULL AND n.rolDestino = :rolDestino)
          )
    """)
    long countAlertasParaUsuarioYRol(@Param("usuarioDestino") Integer usuarioDestino,
                                     @Param("rolDestino") Integer rolDestino);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE Notificacion n
        SET n.leido = true,
            n.fechaLeido = :fechaLeido
        WHERE n.leido = false
          AND (
              (:usuarioDestino IS NOT NULL AND n.usuarioDestino = :usuarioDestino)
              OR (:rolDestino IS NOT NULL AND n.usuarioDestino IS NULL AND n.rolDestino = :rolDestino)
          )
    """)
    int marcarTodasComoLeidasParaUsuarioYRol(@Param("usuarioDestino") Integer usuarioDestino,
                                             @Param("rolDestino") Integer rolDestino,
                                             @Param("fechaLeido") LocalDateTime fechaLeido);
}
