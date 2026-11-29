package bo.gob.lapaz.geopatedu.seguridad.service;

import bo.gob.lapaz.geopatedu.seguridad.dto.AuthResponseDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.CambioContrasenaDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.LoginRequestDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.PersonalApoyoDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.PersonalApoyoUpdateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.TokenValidacionDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioDemostracionDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioUpdateDTO;

import java.util.List;

public interface UsuarioService {

    AuthResponseDTO autenticar(LoginRequestDTO dto);

    AuthResponseDTO autenticar(LoginRequestDTO dto, String ipCliente);

    UsuarioDTO registrarUsuario(UsuarioCreateDTO dto);

    UsuarioDTO actualizarUsuario(Integer idUsuario, UsuarioUpdateDTO dto);

    List<PersonalApoyoDTO> listarPersonalApoyoParaUbm(Integer idUsuarioSolicitante);

    PersonalApoyoDTO actualizarPersonalApoyoParaUbm(Integer idUsuario, PersonalApoyoUpdateDTO dto, Integer idUsuarioSolicitante);

    void darBajaPersonalApoyoParaUbm(Integer idUsuario, Integer idUsuarioSolicitante);

    void reactivarPersonalApoyoParaUbm(Integer idUsuario, Integer idUsuarioSolicitante);

    List<UsuarioDTO> listarUsuariosActivos();

    List<UsuarioDTO> listarTodosUsuarios();

    List<UsuarioDTO> listarUsuariosPorJurisdiccion(Integer idUsuarioSolicitante, Integer rolSolicitante, Integer idUeSolicitante);

    List<UsuarioDTO> listarUsuariosPorJurisdiccion(Integer idUsuarioSolicitante, Integer rolSolicitante, Integer idUeSolicitante, boolean incluirInactivos);

    List<UsuarioDTO> listarPorUnidadEducativa(Integer idUe);

    void darBajaLogica(Integer idUsuario, Integer usuarioModificacion);

    void reactivarUsuario(Integer idUsuario, Integer usuarioModificacion);

    TokenValidacionDTO validarToken(String token);

    String generarHashPassword(String password);

    void cambiarMiContrasena(Integer idUsuarioAutenticado, CambioContrasenaDTO dto);

    void restablecerContrasena(Integer idUsuarioObjetivo, Integer idOperador);

    List<UsuarioDemostracionDTO> listarUsuariosDemostracion();
}

