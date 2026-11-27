package bo.gob.lapaz.geopatedu.seguridad.controller;

import bo.gob.lapaz.geopatedu.common.config.GlobalExceptionHandler;
import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.seguridad.dto.AuthResponseDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.CambioContrasenaDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.LoginRequestDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.PersonalApoyoDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.PersonalApoyoUpdateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.TokenValidacionDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioUpdateDTO;
import bo.gob.lapaz.geopatedu.seguridad.service.UsuarioService;
import jakarta.persistence.EntityNotFoundException;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UsuarioController.class)
@Import(GlobalExceptionHandler.class)
class UsuarioControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @MockitoBean
        private UsuarioService usuarioService;

        @Test
        void testLogin() throws Exception {
                LoginRequestDTO req = LoginRequestDTO.builder()
                                .carnetIdentidad("1234567")
                                .password("password123")
                                .ipOrigen("192.168.1.1")
                                .build();

                AuthResponseDTO resp = AuthResponseDTO.builder()
                                .idUsuario(1)
                                .carnetIdentidad("1234567")
                                .nombres("Juan")
                                .apellidos("Pérez")
                                .rol(4)
                                .idUe(10)
                                .nombreColegio("Colegio Test")
                                .token("test-token-uuid")
                                .build();

                when(usuarioService.autenticar(any(LoginRequestDTO.class), anyString())).thenReturn(resp);

                mockMvc.perform(post("/api/seguridad/usuarios/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.idUsuario").value(1))
                                .andExpect(jsonPath("$.carnetIdentidad").value("1234567"))
                                .andExpect(jsonPath("$.token").value("test-token-uuid"));
        }

        @Test
        void testLogin_PasaIpRemotaDesdeHttpServletRequest() throws Exception {
                LoginRequestDTO req = LoginRequestDTO.builder()
                                .carnetIdentidad("1234567")
                                .password("password123")
                                .ipOrigen("1.2.3.4")
                                .build();

                AuthResponseDTO resp = AuthResponseDTO.builder()
                                .idUsuario(1)
                                .token("test-token-uuid")
                                .build();

                when(usuarioService.autenticar(any(LoginRequestDTO.class), eq("192.168.1.50"))).thenReturn(resp);

                mockMvc.perform(post("/api/seguridad/usuarios/login")
                                .with(request -> {
                                        request.setRemoteAddr("192.168.1.50");
                                        return request;
                                })
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isOk());

                verify(usuarioService).autenticar(any(LoginRequestDTO.class), eq("192.168.1.50"));
        }

        @Test
        void testRegistrar() throws Exception {
                UsuarioCreateDTO req = UsuarioCreateDTO.builder()
                                .carnetIdentidad("7654321")
                                .nombres("Carlos")
                                .apellidos("Ramos")
                                .password("pass123")
                                .rol(4)
                                .idUe(10)
                                .usuarioCreacion(1)
                                .build();

                UsuarioDTO resp = UsuarioDTO.builder()
                                .idUsuario(2)
                                .carnetIdentidad("7654321")
                                .nombres("Carlos")
                                .apellidos("Ramos")
                                .rol(4)
                                .idUe(10)
                                .nombreColegio("Colegio Test")
                                .marcaBaja(false)
                                .build();

                when(usuarioService.registrarUsuario(any(UsuarioCreateDTO.class))).thenReturn(resp);

                mockMvc.perform(post("/api/seguridad/usuarios")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.idUsuario").value(2))
                                .andExpect(jsonPath("$.carnetIdentidad").value("7654321"));
        }

        @Test
        void testListarActivos() throws Exception {
                UsuarioDTO user = UsuarioDTO.builder()
                                .idUsuario(1)
                                .carnetIdentidad("1234567")
                                .nombres("Juan")
                                .apellidos("Pérez")
                                .rol(1)
                                .marcaBaja(false)
                                .build();

                when(usuarioService.listarUsuariosActivos()).thenReturn(List.of(user));

                mockMvc.perform(get("/api/seguridad/usuarios"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$[0].idUsuario").value(1))
                                .andExpect(jsonPath("$[0].nombres").value("Juan"));
        }

        @Test
        void testListarPorUnidadEducativa() throws Exception {
                UsuarioDTO user = UsuarioDTO.builder()
                                .idUsuario(1)
                                .idUe(10)
                                .carnetIdentidad("1234567")
                                .nombres("Juan")
                                .apellidos("Pérez")
                                .build();

                when(usuarioService.listarPorUnidadEducativa(10)).thenReturn(List.of(user));

                mockMvc.perform(get("/api/seguridad/usuarios/unidad-educativa/10"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$[0].idUsuario").value(1))
                                .andExpect(jsonPath("$[0].idUe").value(10));
        }

        @Test
        void testDarBajaLogica() throws Exception {
                mockMvc.perform(patch("/api/seguridad/usuarios/1/baja")
                                .param("usuarioModificacion", "99"))
                                .andExpect(status().isOk());

                verify(usuarioService).darBajaLogica(eq(1), eq(99));
        }

        @Test
        void testDarBajaLogica_ConMarcaBajaFalse_InvocaReactivar() throws Exception {
                mockMvc.perform(patch("/api/seguridad/usuarios/1/baja")
                                .param("usuarioModificacion", "99")
                                .param("marcaBaja", "false"))
                                .andExpect(status().isOk());

                verify(usuarioService).reactivarUsuario(eq(1), eq(99));
        }

        @Test
        void testReactivarUsuario() throws Exception {
                mockMvc.perform(patch("/api/seguridad/usuarios/1/reactivar")
                                .param("usuarioModificacion", "99"))
                                .andExpect(status().isOk());

                verify(usuarioService).reactivarUsuario(eq(1), eq(99));
        }

        @Test
        void testValidarToken() throws Exception {
                TokenValidacionDTO resp = TokenValidacionDTO.builder()
                                .valido(true)
                                .carnetIdentidad("1234567")
                                .idUsuario(1)
                                .rol(1)
                                .nombres("Juan")
                                .apellidos("Pérez")
                                .mensaje("Token válido y activo")
                                .build();

                when(usuarioService.validarToken(eq("jwt.token.test"))).thenReturn(resp);

                mockMvc.perform(get("/api/seguridad/usuarios/validar-token")
                                .param("token", "jwt.token.test"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.valido").value(true))
                                .andExpect(jsonPath("$.carnetIdentidad").value("1234567"))
                                .andExpect(jsonPath("$.idUsuario").value(1));
        }

        @Test
        void testLogin_CamposVacios_RetornaBadRequest400() throws Exception {
                LoginRequestDTO req = LoginRequestDTO.builder()
                                .carnetIdentidad("")
                                .password("")
                                .build();

                mockMvc.perform(post("/api/seguridad/usuarios/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.mensaje").isNotEmpty());
        }

        @Test
        void testRegistrar_CamposInvalidos_RetornaBadRequest400() throws Exception {
                UsuarioCreateDTO req = UsuarioCreateDTO.builder()
                                .carnetIdentidad("")
                                .nombres("")
                                .apellidos("")
                                .password("123")
                                .rol(null)
                                .build();

                mockMvc.perform(post("/api/seguridad/usuarios")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.mensaje").isNotEmpty());
        }

        @Test
        void testGenerarHash() throws Exception {
                when(usuarioService.generarHashPassword(eq("admin123"))).thenReturn("$2a$10$hashedAdmin");

                mockMvc.perform(get("/api/seguridad/usuarios/generar-hash")
                                .requestAttr(OperadorAutenticadoResolver.ATTR_ROL, 1)
                                .param("password", "admin123"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.password").doesNotExist())
                                .andExpect(jsonPath("$.hash").value("$2a$10$hashedAdmin"));
        }

        @Test
        void testGenerarHash_RechazaNoUbmCon403() throws Exception {
                mockMvc.perform(get("/api/seguridad/usuarios/generar-hash")
                                .requestAttr(OperadorAutenticadoResolver.ATTR_ROL, 4)
                                .param("password", "admin123"))
                                .andExpect(status().isForbidden())
                                .andExpect(jsonPath("$.status").value(403));
        }

        @Test
        void testActualizar_ExitosoSinPassword_Retorna200() throws Exception {
                UsuarioUpdateDTO req = UsuarioUpdateDTO.builder()
                                .carnetIdentidad("7654321")
                                .nombres("Carlos Alberto")
                                .apellidos("Ramos")
                                .password("")
                                .rol(4)
                                .idUe(10)
                                .usuarioModificacion(1)
                                .build();

                UsuarioDTO resp = UsuarioDTO.builder()
                                .idUsuario(2)
                                .carnetIdentidad("7654321")
                                .nombres("Carlos Alberto")
                                .apellidos("Ramos")
                                .rol(4)
                                .idUe(10)
                                .marcaBaja(false)
                                .build();

                when(usuarioService.actualizarUsuario(eq(2), any(UsuarioUpdateDTO.class))).thenReturn(resp);

                mockMvc.perform(put("/api/seguridad/usuarios/2")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.idUsuario").value(2))
                                .andExpect(jsonPath("$.nombres").value("Carlos Alberto"));
        }

        @Test
        void testActualizar_CamposInvalidos_Retorna400() throws Exception {
                UsuarioUpdateDTO req = UsuarioUpdateDTO.builder()
                                .carnetIdentidad("")
                                .nombres("")
                                .apellidos("")
                                .rol(null)
                                .build();

                mockMvc.perform(put("/api/seguridad/usuarios/2")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.mensaje").isNotEmpty());
        }

        @Test
        void testActualizar_NoEncontrado_Retorna404() throws Exception {
                UsuarioUpdateDTO req = UsuarioUpdateDTO.builder()
                                .carnetIdentidad("7654321")
                                .nombres("Carlos")
                                .apellidos("Ramos")
                                .rol(1)
                                .usuarioModificacion(1)
                                .build();

                when(usuarioService.actualizarUsuario(eq(999), any(UsuarioUpdateDTO.class)))
                                .thenThrow(new EntityNotFoundException("Usuario no encontrado con ID: 999"));

                mockMvc.perform(put("/api/seguridad/usuarios/999")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.mensaje").value("Usuario no encontrado con ID: 999"));
        }

        @Test
        void testListarPersonalApoyo_ExitosoYAccesoDenegado403() throws Exception {
                PersonalApoyoDTO sec = PersonalApoyoDTO.builder()
                                .idUsuario(51)
                                .carnetIdentidad("510001")
                                .nombres("Ana")
                                .apellidos("Gómez")
                                .rol(5)
                                .idUe(10)
                                .nombreColegio("U.E. Copacabana")
                                .codigoSieAcademico("80730010")
                                .marcaBaja(false)
                                .build();

                when(usuarioService.listarPersonalApoyoParaUbm(eq(1))).thenReturn(List.of(sec));

                mockMvc.perform(get("/api/seguridad/usuarios/personal-apoyo")
                                .param("idUsuarioSolicitante", "1"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$[0].idUsuario").value(51))
                                .andExpect(jsonPath("$[0].codigoSieAcademico").value("80730010"));

                when(usuarioService.listarPersonalApoyoParaUbm(eq(3)))
                                .thenThrow(new SecurityException("Acceso denegado: exclusivo UBM"));

                mockMvc.perform(get("/api/seguridad/usuarios/personal-apoyo")
                                .param("idUsuarioSolicitante", "3"))
                                .andExpect(status().isForbidden())
                                .andExpect(jsonPath("$.mensaje").value("Acceso denegado: exclusivo UBM"));
        }

        @Test
        void testActualizarPersonalApoyo_SinPassword_Retorna200() throws Exception {
                PersonalApoyoUpdateDTO req = PersonalApoyoUpdateDTO.builder()
                                .carnetIdentidad("510001")
                                .nombres("Ana Editada")
                                .apellidos("Gómez")
                                .password("")
                                .rol(5)
                                .idUe(20)
                                .usuarioModificacion(1)
                                .build();

                PersonalApoyoDTO resp = PersonalApoyoDTO.builder()
                                .idUsuario(51)
                                .carnetIdentidad("510001")
                                .nombres("Ana Editada")
                                .apellidos("Gómez")
                                .rol(5)
                                .idUe(20)
                                .nombreColegio("U.E. Bolívar")
                                .marcaBaja(false)
                                .build();

                when(usuarioService.actualizarPersonalApoyoParaUbm(eq(51), any(PersonalApoyoUpdateDTO.class), eq(1)))
                                .thenReturn(resp);

                mockMvc.perform(put("/api/seguridad/usuarios/personal-apoyo/51")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.idUsuario").value(51))
                                .andExpect(jsonPath("$.idUe").value(20));
        }

        @Test
        void testListarConIncluirInactivosTrue_YEndpointsBajaReactivarPersonalApoyo() throws Exception {
                UsuarioDTO inactivo = UsuarioDTO.builder()
                                .idUsuario(77)
                                .carnetIdentidad("7700077")
                                .nombres("Inactivo")
                                .apellidos("Prueba")
                                .rol(4)
                                .marcaBaja(true)
                                .build();

                when(usuarioService.listarUsuariosPorJurisdiccion(eq(1), eq(1), eq(null), eq(true)))
                                .thenReturn(List.of(inactivo));

                mockMvc.perform(get("/api/seguridad/usuarios")
                                .param("idUsuarioSolicitante", "1")
                                .param("rolSolicitante", "1")
                                .param("incluirInactivos", "true"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$[0].idUsuario").value(77))
                                .andExpect(jsonPath("$[0].marcaBaja").value(true));

                mockMvc.perform(patch("/api/seguridad/usuarios/personal-apoyo/51/baja")
                                .param("usuarioModificacion", "1"))
                                .andExpect(status().isOk());
                verify(usuarioService).darBajaPersonalApoyoParaUbm(eq(51), eq(1));

                mockMvc.perform(patch("/api/seguridad/usuarios/personal-apoyo/51/reactivar")
                                .param("usuarioModificacion", "1"))
                                .andExpect(status().isOk());
                verify(usuarioService).reactivarPersonalApoyoParaUbm(eq(51), eq(1));
        }

        @Test
        void testCambiarMiContrasena_ConJwtRetorna200YDelegaConIdAutenticado() throws Exception {
                CambioContrasenaDTO req = CambioContrasenaDTO.builder()
                                .passwordActual("123456")
                                .passwordNueva("NuevaClave#2026")
                                .confirmacionPassword("NuevaClave#2026")
                                .build();

                mockMvc.perform(patch("/api/seguridad/usuarios/mi-contrasena")
                                .requestAttr(OperadorAutenticadoResolver.ATTR_ID_USUARIO, 15)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.mensaje").value("Contraseña actualizada exitosamente."));

                verify(usuarioService).cambiarMiContrasena(eq(15), any(CambioContrasenaDTO.class));
        }

        @Test
        void testCambiarMiContrasena_SinJwtRetorna403() throws Exception {
                CambioContrasenaDTO req = CambioContrasenaDTO.builder()
                                .passwordActual("123456")
                                .passwordNueva("NuevaClave#2026")
                                .confirmacionPassword("NuevaClave#2026")
                                .build();

                mockMvc.perform(patch("/api/seguridad/usuarios/mi-contrasena")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isForbidden());
        }
}
