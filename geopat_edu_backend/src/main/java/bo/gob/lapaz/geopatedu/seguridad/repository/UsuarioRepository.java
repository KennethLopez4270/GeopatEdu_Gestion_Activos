package bo.gob.lapaz.geopatedu.seguridad.repository;

import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    Optional<Usuario> findByCarnetIdentidadAndMarcaBajaFalse(String carnetIdentidad);

    Optional<Usuario> findByCarnetIdentidad(String carnetIdentidad);

    boolean existsByCarnetIdentidad(String carnetIdentidad);

    boolean existsByCarnetIdentidadAndIdUsuarioNot(String carnetIdentidad, Integer idUsuario);

    List<Usuario> findByMarcaBajaFalseOrderByApellidosAsc();

    List<Usuario> findAllByOrderByApellidosAsc();

    List<Usuario> findByUnidadEducativa_IdUeAndMarcaBajaFalse(Integer idUe);

    boolean existsByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(Integer rol, Integer idUe);

    boolean existsByRolAndUnidadEducativa_IdUeAndMarcaBajaFalseAndIdUsuarioNot(Integer rol, Integer idUe, Integer idUsuario);

    Optional<Usuario> findFirstByRolAndUnidadEducativa_IdUeAndMarcaBajaFalseAndIdUsuarioNot(Integer rol, Integer idUe, Integer idUsuario);

    List<Usuario> findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(Integer rol, Integer idUe);

    List<Usuario> findByRolInOrderByApellidosAsc(List<Integer> roles);

    List<Usuario> findByRolInAndMarcaBajaFalseOrderByApellidosAsc(List<Integer> roles);

    List<Usuario> findByRolOrderByApellidosAsc(Integer rol);

    List<Usuario> findByRolAndMarcaBajaFalseOrderByApellidosAsc(Integer rol);

    List<Usuario> findByRolInAndUnidadEducativa_IdUeOrderByApellidosAsc(List<Integer> roles, Integer idUe);

    List<Usuario> findByRolInAndUnidadEducativa_IdUeAndMarcaBajaFalseOrderByApellidosAsc(List<Integer> roles, Integer idUe);

    List<Usuario> findByRolInAndUnidadEducativaIsNullAndMarcaBajaFalseOrderByApellidosAsc(List<Integer> roles);
}
