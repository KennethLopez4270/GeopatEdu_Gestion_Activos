package bo.gob.lapaz.geopatedu.seguridad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.seguridad.dto.AuthResponseDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.CambioContrasenaDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.LoginRequestDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.PersonalApoyoDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.PersonalApoyoUpdateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.TokenValidacionDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioDemostracionDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioUpdateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import io.jsonwebtoken.Claims;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

        @Mock
        private UsuarioRepository usuarioRepository;

        @Mock
        private UnidadEducativaRepository unidadEducativaRepository;

        @Mock
        private BitacoraAuditoriaService bitacoraAuditoriaService;

        @Mock
        private PasswordEncoder passwordEncoder;

        @Mock
        private JwtService jwtService;

        @Mock
        private RelevoCustodiaRepository relevoCustodiaRepository;

        @Mock
        private ActivoFijoRepository activoFijoRepository;

        @InjectMocks
        private UsuarioServiceImpl usuarioService;

        private Usuario usuario;
        private UnidadEducativa unidadEducativa;

        @BeforeEach
        void setUp() {
                unidadEducativa = new UnidadEducativa();
                unidadEducativa.setIdUe(100);
                unidadEducativa.setNombreColegio("Colegio Simón Bolívar");

                usuario = new Usuario();
                usuario.setIdUsuario(1);
                usuario.setCarnetIdentidad("1234567");
                usuario.setNombres("Juan");
                usuario.setApellidos("Pérez");
                usuario.setRol(4);
                usuario.setContrasenaHash("$2a$10$hashedPassword");
                usuario.setUnidadEducativa(unidadEducativa);
                usuario.setMarcaBaja(false);
                usuario.setFechaCreacion(LocalDateTime.now());
                usuario.setUsuarioCreacion(1);
        }

        @Test
        void testAutenticarExitoso() {
                LoginRequestDTO dto = LoginRequestDTO.builder()
                                .carnetIdentidad("1234567")
                                .password("password123")
                                .ipOrigen("192.168.1.10")
                                .build();

                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("1234567"))
                                .thenReturn(Optional.of(usuario));
                when(passwordEncoder.matches("password123", "$2a$10$hashedPassword")).thenReturn(true);
                when(jwtService.generarToken(usuario)).thenReturn("mocked.jwt.token");

                AuthResponseDTO response = usuarioService.autenticar(dto);

                assertNotNull(response);
                assertEquals(1, response.getIdUsuario());
                assertEquals("1234567", response.getCarnetIdentidad());
                assertEquals("Colegio Simón Bolívar", response.getNombreColegio());
                assertEquals("mocked.jwt.token", response.getToken());

                verify(bitacoraAuditoriaService).registrarEvento(any(BitacoraCreateDTO.class));
        }

        @Test
        void testAutenticar_GuardaIpRealDeLaPeticionIgnorandoCliente() {
                LoginRequestDTO dto = LoginRequestDTO.builder()
                                .carnetIdentidad("1234567")
                                .password("password123")
                                .ipOrigen("1.1.1.1") // IP manipulada por cliente que debe ser ignorada
                                .build();

                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("1234567"))
                                .thenReturn(Optional.of(usuario));
                when(passwordEncoder.matches("password123", "$2a$10$hashedPassword")).thenReturn(true);
                when(jwtService.generarToken(usuario)).thenReturn("mocked.jwt.token");

                usuarioService.autenticar(dto, "190.181.45.22"); // IP real de la conexión remota

                ArgumentCaptor<BitacoraCreateDTO> captor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
                verify(bitacoraAuditoriaService).registrarEvento(captor.capture());
                assertEquals("190.181.45.22", captor.getValue().getIpOrigen());
                assertEquals("INICIO_SESION", captor.getValue().getAccionRealizada());
        }

        @Test
        void testAutenticarPasswordInvalido() {
                LoginRequestDTO dto = LoginRequestDTO.builder()
                                .carnetIdentidad("1234567")
                                .password("wrongpassword")
                                .build();

                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("1234567"))
                                .thenReturn(Optional.of(usuario));
                when(passwordEncoder.matches("wrongpassword", "$2a$10$hashedPassword")).thenReturn(false);

                ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                                () -> usuarioService.autenticar(dto));
                assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        }

        @Test
        void testRegistrarUsuarioDirectorExitoso() {
                UsuarioCreateDTO dto = UsuarioCreateDTO.builder()
                                .carnetIdentidad("7654321")
                                .nombres("Ana")
                                .apellidos("Gómez")
                                .password("Secret123!")
                                .rol(4)
                                .idUe(100)
                                .usuarioCreacion(1)
                                .build();

                when(usuarioRepository.existsByCarnetIdentidad("7654321")).thenReturn(false);
                when(unidadEducativaRepository.findById(100)).thenReturn(Optional.of(unidadEducativa));
                when(passwordEncoder.encode("Secret123!")).thenReturn("$2a$10$encodedPassword");
                when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocation -> {
                        Usuario u = invocation.getArgument(0);
                        u.setIdUsuario(2);
                        return u;
                });

                UsuarioDTO result = usuarioService.registrarUsuario(dto);

                assertNotNull(result);
                assertEquals(2, result.getIdUsuario());
                assertEquals("7654321", result.getCarnetIdentidad());
                assertEquals(100, result.getIdUe());
                assertEquals("Colegio Simón Bolívar", result.getNombreColegio());
                assertFalse(result.getMarcaBaja());
        }

        @Test
        void testRegistrarUsuarioDirectorSinUeFalla() {
                UsuarioCreateDTO dto = UsuarioCreateDTO.builder()
                                .carnetIdentidad("7654321")
                                .nombres("Ana")
                                .apellidos("Gómez")
                                .password("Secret123!")
                                .rol(4)
                                .idUe(null)
                                .build();

                when(usuarioRepository.existsByCarnetIdentidad("7654321")).thenReturn(false);

                assertThrows(IllegalArgumentException.class, () -> usuarioService.registrarUsuario(dto));
        }

        @Test
        void testRegistrarUsuarioCiDuplicado() {
                UsuarioCreateDTO dto = UsuarioCreateDTO.builder()
                                .carnetIdentidad("1234567")
                                .build();

                when(usuarioRepository.existsByCarnetIdentidad("1234567")).thenReturn(true);

                assertThrows(IllegalArgumentException.class, () -> usuarioService.registrarUsuario(dto));
        }

        @Test
        void testRegistrarSecretariaCupoLlenoFalla() {
                UsuarioCreateDTO dto = UsuarioCreateDTO.builder()
                                .carnetIdentidad("5555555")
                                .nombres("Sonia")
                                .apellidos("Quispe")
                                .password("Secret123!")
                                .rol(5)
                                .idUe(100)
                                .build();

                when(usuarioRepository.existsByCarnetIdentidad("5555555")).thenReturn(false);
                when(usuarioRepository.existsByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(5, 100)).thenReturn(true);

                assertThrows(IllegalArgumentException.class, () -> usuarioService.registrarUsuario(dto));
        }

        @Test
        void testListarUsuariosActivos() {
                when(usuarioRepository.findByMarcaBajaFalseOrderByApellidosAsc()).thenReturn(List.of(usuario));

                List<UsuarioDTO> result = usuarioService.listarUsuariosActivos();

                assertEquals(1, result.size());
                assertEquals("Juan", result.get(0).getNombres());
        }

        @Test
        void testDarBajaLogica() {
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario));

                usuarioService.darBajaLogica(1, 99);

                assertTrue(usuario.getMarcaBaja());
                assertEquals(99, usuario.getUsuarioModificacion());
                assertNotNull(usuario.getFechaModificacion());
                verify(usuarioRepository).save(usuario);
                verify(bitacoraAuditoriaService).registrarEvento(any(BitacoraCreateDTO.class));
        }

        @Test
        void testReactivarUsuario_Exito_VacanteLibre() {
                usuario.setMarcaBaja(true);
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario));
                when(usuarioRepository.existsByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, 100)).thenReturn(false);

                usuarioService.reactivarUsuario(1, 99);

                assertFalse(usuario.getMarcaBaja());
                assertEquals(99, usuario.getUsuarioModificacion());
                assertNotNull(usuario.getFechaModificacion());
                verify(usuarioRepository).save(usuario);
                verify(bitacoraAuditoriaService).registrarEvento(any(BitacoraCreateDTO.class));
        }

        @Test
        void testReactivarUsuario_Rechazada_CupoOcupado() {
                usuario.setMarcaBaja(true);
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario));
                when(usuarioRepository.existsByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, 100)).thenReturn(true);

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> usuarioService.reactivarUsuario(1, 99));

                assertTrue(ex.getMessage()
                                .contains("Ya existe un funcionario activo con el rol de Director en esta Unidad Educativa"));
                verify(usuarioRepository, never()).save(usuario);
        }

        @Test
        void testReactivarUsuario_Exito_Rol1Admin_SinRestriccionUe() {
                Usuario admin = new Usuario();
                admin.setIdUsuario(2);
                admin.setRol(1);
                admin.setMarcaBaja(true);

                when(usuarioRepository.findById(2)).thenReturn(Optional.of(admin));

                usuarioService.reactivarUsuario(2, null);
                assertFalse(admin.getMarcaBaja());
                verify(usuarioRepository).save(admin);
                verify(usuarioRepository, never()).existsByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(eq(1), any());
        }

        @Test
        void testReactivarUsuario_Exito_Rol3Dme_SinRestriccionUe() {
                Usuario dme = new Usuario();
                dme.setIdUsuario(3);
                dme.setRol(3);
                dme.setMarcaBaja(true);

                when(usuarioRepository.findById(3)).thenReturn(Optional.of(dme));

                usuarioService.reactivarUsuario(3, null);
                assertFalse(dme.getMarcaBaja());
                verify(usuarioRepository).save(dme);
                verify(usuarioRepository, never()).existsByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(eq(3), any());
        }

        @Test
        void testValidarToken_Valido() {
                Claims claims = mock(Claims.class);
                when(claims.get("idUsuario", Integer.class)).thenReturn(1);

                when(jwtService.validarToken("valid.token")).thenReturn(true);
                when(jwtService.extraerClaims("valid.token")).thenReturn(claims);
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario));

                TokenValidacionDTO result = usuarioService.validarToken("valid.token");

                assertTrue(result.isValido());
                assertEquals("1234567", result.getCarnetIdentidad());
                assertEquals(1, result.getIdUsuario());
                assertEquals(4, result.getRol());
                assertEquals("Juan", result.getNombres());
                assertEquals(100, result.getIdUe());
                assertEquals("Token válido y activo", result.getMensaje());
        }

        @Test
        void testValidarToken_Invalido() {
                when(jwtService.validarToken("invalid.token")).thenReturn(false);

                TokenValidacionDTO result = usuarioService.validarToken("invalid.token");

                assertFalse(result.isValido());
                assertNotNull(result.getMensaje());
        }

        @Test
        void testGenerarHashPassword() {
                when(passwordEncoder.encode("secret123")).thenReturn("$2a$10$hashedSecret");

                String hash = usuarioService.generarHashPassword("secret123");

                assertEquals("$2a$10$hashedSecret", hash);
                verify(passwordEncoder).encode("secret123");
        }

        @Test
        void testListarUsuariosDemostracion() {
                UnidadEducativa ue1 = new UnidadEducativa();
                ue1.setIdUe(1);
                ue1.setNombreColegio("Colegio B");
                ue1.setTurno(1);

                UnidadEducativa ue2 = new UnidadEducativa();
                ue2.setIdUe(2);
                ue2.setNombreColegio("Colegio A");
                ue2.setTurno(2);

                Usuario u1 = new Usuario();
                u1.setIdUsuario(1);
                u1.setRol(4);
                u1.setNombres("Carlos");
                u1.setApellidos("Perez");
                u1.setCarnetIdentidad("4001");
                u1.setContrasenaHash("$2a$10$secretHash1");
                u1.setUnidadEducativa(ue1);
                u1.setMarcaBaja(false);

                Usuario u2 = new Usuario();
                u2.setIdUsuario(2);
                u2.setRol(1);
                u2.setNombres("Admin");
                u2.setApellidos("General");
                u2.setCarnetIdentidad("1001");
                u2.setContrasenaHash("$2a$10$secretHash2");
                u2.setUnidadEducativa(null);
                u2.setMarcaBaja(false);

                Usuario u3 = new Usuario();
                u3.setIdUsuario(3);
                u3.setRol(4);
                u3.setNombres("Ana");
                u3.setApellidos("Gomez");
                u3.setCarnetIdentidad("4002");
                u3.setContrasenaHash("$2a$10$secretHash3");
                u3.setUnidadEducativa(ue2);
                u3.setMarcaBaja(false);

                when(usuarioRepository.findByMarcaBajaFalseOrderByApellidosAsc())
                                .thenReturn(List.of(u1, u2, u3));

                List<UsuarioDemostracionDTO> resultado = usuarioService.listarUsuariosDemostracion();

                assertNotNull(resultado);
                assertEquals(3, resultado.size());
                // Primer lugar: rol 1 (Admin)
                assertEquals(1, resultado.get(0).getRol());
                assertEquals("1001", resultado.get(0).getCarnetIdentidad());
                org.junit.jupiter.api.Assertions.assertNull(resultado.get(0).getNombreColegio());
                org.junit.jupiter.api.Assertions.assertNull(resultado.get(0).getTurno());

                // Segundo lugar: rol 4, Colegio A
                assertEquals(4, resultado.get(1).getRol());
                assertEquals("Colegio A", resultado.get(1).getNombreColegio());
                assertEquals("Tarde", resultado.get(1).getTurno());

                // Tercer lugar: rol 4, Colegio B
                assertEquals(4, resultado.get(2).getRol());
                assertEquals("Colegio B", resultado.get(2).getNombreColegio());
                assertEquals("Mañana", resultado.get(2).getTurno());
        }

        @Test
        void testRegistrarDirectorUeSinTitular_ActualizaTitularidad() {
                unidadEducativa.setUsuarioDirectorTitularActual(null);

                UsuarioCreateDTO dto = UsuarioCreateDTO.builder()
                                .carnetIdentidad("7771111")
                                .nombres("Carlos")
                                .apellidos("Mendoza")
                                .password("Clave123!")
                                .rol(4)
                                .idUe(100)
                                .build();

                when(usuarioRepository.existsByCarnetIdentidad("7771111")).thenReturn(false);
                when(unidadEducativaRepository.findById(100)).thenReturn(Optional.of(unidadEducativa));
                when(passwordEncoder.encode("Clave123!")).thenReturn("$2a$10$encodedKey");
                when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
                        Usuario u = inv.getArgument(0);
                        u.setIdUsuario(50);
                        return u;
                });

                UsuarioDTO res = usuarioService.registrarUsuario(dto);

                assertNotNull(res);
                assertEquals(50, res.getIdUsuario());
                assertEquals(50, unidadEducativa.getUsuarioDirectorTitularActual());
                assertTrue(res.getEsTitularActual());
                verify(unidadEducativaRepository).save(unidadEducativa);
        }

        @Test
        void testRegistrarDirectorUeConTitularSinConfirmacion_FallaConMensaje() {
                unidadEducativa.setUsuarioDirectorTitularActual(10);
                Usuario directorActual = new Usuario();
                directorActual.setIdUsuario(10);
                directorActual.setNombres("Víctor Hugo");
                directorActual.setApellidos("Morales Mamani");
                directorActual.setMarcaBaja(false);

                UsuarioCreateDTO dto = UsuarioCreateDTO.builder()
                                .carnetIdentidad("7772222")
                                .nombres("Ramiro")
                                .apellidos("Quispe")
                                .password("Clave123!")
                                .rol(4)
                                .idUe(100)
                                .confirmarCambioDirector(false)
                                .build();

                when(usuarioRepository.existsByCarnetIdentidad("7772222")).thenReturn(false);
                when(unidadEducativaRepository.findById(100)).thenReturn(Optional.of(unidadEducativa));
                when(usuarioRepository.findById(10)).thenReturn(Optional.of(directorActual));

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> usuarioService.registrarUsuario(dto));

                assertTrue(ex.getMessage().contains("Víctor Hugo Morales Mamani"));
                assertTrue(ex.getMessage().contains("Debe confirmar explícitamente el cambio de director"));
                verify(usuarioRepository, never()).save(any(Usuario.class));
        }

        @Test
        void testRegistrarDirectorUeConTitularConfirmado_RelevoEnCursoFalla() {
                unidadEducativa.setUsuarioDirectorTitularActual(10);
                Usuario directorActual = new Usuario();
                directorActual.setIdUsuario(10);
                directorActual.setNombres("Víctor Hugo");
                directorActual.setApellidos("Morales Mamani");
                directorActual.setMarcaBaja(false);

                UsuarioCreateDTO dto = UsuarioCreateDTO.builder()
                                .carnetIdentidad("7773333")
                                .nombres("Ramiro")
                                .apellidos("Quispe")
                                .password("Clave123!")
                                .rol(4)
                                .idUe(100)
                                .confirmarCambioDirector(true)
                                .build();

                when(usuarioRepository.existsByCarnetIdentidad("7773333")).thenReturn(false);
                when(unidadEducativaRepository.findById(100)).thenReturn(Optional.of(unidadEducativa));
                when(usuarioRepository.findById(10)).thenReturn(Optional.of(directorActual));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(100), any()))
                                .thenReturn(true);

                IllegalStateException ex = assertThrows(IllegalStateException.class,
                                () -> usuarioService.registrarUsuario(dto));

                assertTrue(ex.getMessage().contains("tiene un proceso de Relevo de Custodia en curso"));
                verify(usuarioRepository, never()).save(any(Usuario.class));
        }

        @Test
        void testRegistrarDirectorUeConTitularConfirmadoSinActivos_ActualizaTitularidadYDesvinculaAnterior() {
                unidadEducativa.setUsuarioDirectorTitularActual(10);
                Usuario directorActual = new Usuario();
                directorActual.setIdUsuario(10);
                directorActual.setNombres("Víctor Hugo");
                directorActual.setApellidos("Morales Mamani");
                directorActual.setUnidadEducativa(unidadEducativa);
                directorActual.setMarcaBaja(false);

                UsuarioCreateDTO dto = UsuarioCreateDTO.builder()
                                .carnetIdentidad("7774444")
                                .nombres("Nuevo")
                                .apellidos("Director")
                                .password("Clave123!")
                                .rol(4)
                                .idUe(100)
                                .confirmarCambioDirector(true)
                                .build();

                when(usuarioRepository.existsByCarnetIdentidad("7774444")).thenReturn(false);
                when(unidadEducativaRepository.findById(100)).thenReturn(Optional.of(unidadEducativa));
                when(usuarioRepository.findById(10)).thenReturn(Optional.of(directorActual));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(100), any()))
                                .thenReturn(false);
                when(passwordEncoder.encode("Clave123!")).thenReturn("$2a$10$encodedKey");
                when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
                        Usuario u = inv.getArgument(0);
                        if (u.getIdUsuario() == null) {
                                u.setIdUsuario(60);
                        }
                        return u;
                });
                when(activoFijoRepository.contarActivosCustodioEnUe(10, 100)).thenReturn(0L);

                UsuarioDTO res = usuarioService.registrarUsuario(dto);

                assertNotNull(res);
                assertEquals(60, res.getIdUsuario());
                assertEquals(60, unidadEducativa.getUsuarioDirectorTitularActual());
                org.junit.jupiter.api.Assertions.assertNull(directorActual.getUnidadEducativa());
                verify(usuarioRepository).save(directorActual);
                verify(relevoCustodiaRepository, never()).save(any());
        }

        @Test
        void testRegistrarDirectorUeConTitularConfirmadoConActivos_AbreRelevoAutomaticoYActualizaTitularidad() {
                unidadEducativa.setUsuarioDirectorTitularActual(10);
                Usuario directorActual = new Usuario();
                directorActual.setIdUsuario(10);
                directorActual.setNombres("Víctor Hugo");
                directorActual.setApellidos("Morales Mamani");
                directorActual.setUnidadEducativa(unidadEducativa);
                directorActual.setMarcaBaja(false);

                UsuarioCreateDTO dto = UsuarioCreateDTO.builder()
                                .carnetIdentidad("7775555")
                                .nombres("Entrante")
                                .apellidos("Director")
                                .password("Clave123!")
                                .rol(4)
                                .idUe(100)
                                .confirmarCambioDirector(true)
                                .build();

                when(usuarioRepository.existsByCarnetIdentidad("7775555")).thenReturn(false);
                when(unidadEducativaRepository.findById(100)).thenReturn(Optional.of(unidadEducativa));
                when(usuarioRepository.findById(10)).thenReturn(Optional.of(directorActual));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(100), any()))
                                .thenReturn(false);
                when(passwordEncoder.encode("Clave123!")).thenReturn("$2a$10$encodedKey");
                when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
                        Usuario u = inv.getArgument(0);
                        if (u.getIdUsuario() == null) {
                                u.setIdUsuario(70);
                        }
                        return u;
                });
                when(activoFijoRepository.contarActivosCustodioEnUe(10, 100)).thenReturn(12L);

                UsuarioDTO res = usuarioService.registrarUsuario(dto);

                assertNotNull(res);
                assertEquals(70, res.getIdUsuario());
                assertEquals(70, unidadEducativa.getUsuarioDirectorTitularActual());

                ArgumentCaptor<RelevoCustodia> relevoCaptor = ArgumentCaptor.forClass(RelevoCustodia.class);
                verify(relevoCustodiaRepository).save(relevoCaptor.capture());
                RelevoCustodia relevoGuardado = relevoCaptor.getValue();
                assertEquals("PENDIENTE_FIRMA", relevoGuardado.getEstadoRelevo());
                assertEquals(10, relevoGuardado.getDirectorSaliente().getIdUsuario());
                assertEquals(70, relevoGuardado.getDirectorEntrante().getIdUsuario());
                assertEquals(100, relevoGuardado.getUnidadEducativa().getIdUe());
        }

        @Test
        void testRegistrarUsuarioDirectorSinUeConPermitirSinUeTrue_CreaDisponibleEnCatalogoSinTocarUeNiRelevo() {
                Usuario adminUbm = new Usuario();
                adminUbm.setIdUsuario(1);
                adminUbm.setRol(1);

                UsuarioCreateDTO dto = UsuarioCreateDTO.builder()
                                .carnetIdentidad("8888888")
                                .nombres("Sonia")
                                .apellidos("Quispe")
                                .password("Password123!")
                                .rol(4)
                                .idUe(null)
                                .usuarioCreacion(1)
                                .permitirSinUe(true)
                                .build();

                when(usuarioRepository.existsByCarnetIdentidad("8888888")).thenReturn(false);
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                when(passwordEncoder.encode("Password123!")).thenReturn("$2a$10$hashSeguro");
                when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
                        Usuario u = inv.getArgument(0);
                        u.setIdUsuario(99);
                        return u;
                });

                UsuarioDTO result = usuarioService.registrarUsuario(dto);

                assertNotNull(result);
                assertEquals(99, result.getIdUsuario());
                assertEquals("8888888", result.getCarnetIdentidad());
                assertEquals(4, result.getRol());
                org.junit.jupiter.api.Assertions.assertNull(result.getIdUe());
                assertFalse(result.getMarcaBaja());
                verify(passwordEncoder).encode("Password123!");
                verify(unidadEducativaRepository, never()).save(any());
                verify(relevoCustodiaRepository, never()).save(any());
        }

        @Test
        void testActualizarUsuario_DatosPersonalesSinPassword_ConservaHashYRegistraBitacora() {
                Usuario admin = new Usuario();
                admin.setIdUsuario(1);
                admin.setRol(1);

                Usuario director = new Usuario();
                director.setIdUsuario(20);
                director.setCarnetIdentidad("4000020");
                director.setNombres("Carlos");
                director.setApellidos("Mendoza");
                director.setRol(4);
                director.setContrasenaHash("$2a$10$hashOriginalIntacto");
                director.setUnidadEducativa(unidadEducativa);
                director.setMarcaBaja(false);

                UsuarioUpdateDTO dto = UsuarioUpdateDTO.builder()
                                .carnetIdentidad("  4000020LP  ")
                                .nombres("  Carlos Alberto ")
                                .apellidos(" Mendoza Quispe ")
                                .password("")
                                .rol(4)
                                .idUe(100)
                                .usuarioModificacion(1)
                                .build();

                when(usuarioRepository.findById(20)).thenReturn(Optional.of(director));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));
                when(usuarioRepository.existsByCarnetIdentidadAndIdUsuarioNot("4000020LP", 20)).thenReturn(false);
                when(unidadEducativaRepository.findById(100)).thenReturn(Optional.of(unidadEducativa));
                when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

                UsuarioDTO res = usuarioService.actualizarUsuario(20, dto);

                assertEquals("4000020LP", res.getCarnetIdentidad());
                assertEquals("Carlos Alberto", res.getNombres());
                assertEquals("Mendoza Quispe", res.getApellidos());
                assertEquals("$2a$10$hashOriginalIntacto", director.getContrasenaHash());
                assertEquals(1, director.getUsuarioModificacion());
                assertNotNull(director.getFechaModificacion());
                verify(passwordEncoder, never()).encode(any());

                ArgumentCaptor<BitacoraCreateDTO> bitacoraCaptor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
                verify(bitacoraAuditoriaService).registrarEvento(bitacoraCaptor.capture());
                assertEquals(1, bitacoraCaptor.getValue().getIdUsuario());
                assertEquals("EDICION_USUARIO", bitacoraCaptor.getValue().getAccionRealizada());
                assertEquals("usuarios", bitacoraCaptor.getValue().getTablaAfectada());
                assertEquals(20, bitacoraCaptor.getValue().getIdRegistroAfectado());
                assertTrue(bitacoraCaptor.getValue().getDetalleCambio().contains("4000020LP"));
        }

        @Test
        void testActualizarUsuario_ConPasswordOpcional_CifraConBCrypt() {
                Usuario admin = new Usuario();
                admin.setIdUsuario(1);
                admin.setRol(1);

                Usuario objetivo = new Usuario();
                objetivo.setIdUsuario(21);
                objetivo.setCarnetIdentidad("5000021");
                objetivo.setNombres("Elena");
                objetivo.setApellidos("Vargas");
                objetivo.setRol(1);
                objetivo.setContrasenaHash("$2a$10$viejo");
                objetivo.setMarcaBaja(false);

                UsuarioUpdateDTO dto = UsuarioUpdateDTO.builder()
                                .carnetIdentidad("5000021")
                                .nombres("Elena")
                                .apellidos("Vargas")
                                .password("NuevaClave2026!")
                                .rol(1)
                                .usuarioModificacion(1)
                                .build();

                when(usuarioRepository.findById(21)).thenReturn(Optional.of(objetivo));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));
                when(usuarioRepository.existsByCarnetIdentidadAndIdUsuarioNot("5000021", 21)).thenReturn(false);
                when(passwordEncoder.encode("NuevaClave2026!")).thenReturn("$2a$10$nuevoHash");
                when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

                UsuarioDTO res = usuarioService.actualizarUsuario(21, dto);

                assertEquals("$2a$10$nuevoHash", objetivo.getContrasenaHash());
                assertFalse(res.getTieneActivosEnCustodia());
                assertFalse(res.getEsEntranteEnRelevo());
                verify(passwordEncoder).encode("NuevaClave2026!");
                verify(activoFijoRepository, never()).existsByUsuarioCustodioAndMarcaBajaFalse(any());
        }

        @Test
        void testActualizarUsuario_CiDuplicadoEnOtroUsuario_Rechaza() {
                Usuario objetivo = new Usuario();
                objetivo.setIdUsuario(22);
                objetivo.setCarnetIdentidad("6000022");
                objetivo.setRol(1);
                objetivo.setMarcaBaja(false);

                UsuarioUpdateDTO dto = UsuarioUpdateDTO.builder()
                                .carnetIdentidad("1234567")
                                .nombres("Pedro")
                                .apellidos("López")
                                .rol(1)
                                .usuarioModificacion(1)
                                .build();

                when(usuarioRepository.findById(22)).thenReturn(Optional.of(objetivo));
                when(usuarioRepository.existsByCarnetIdentidadAndIdUsuarioNot("1234567", 22)).thenReturn(true);

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> usuarioService.actualizarUsuario(22, dto));
                assertTrue(ex.getMessage().contains("carnet de identidad"));
                verify(usuarioRepository, never()).save(any());
        }

        @Test
        void testActualizarUsuario_InactivoONoExiste_Rechaza() {
                UsuarioUpdateDTO dto = UsuarioUpdateDTO.builder()
                                .carnetIdentidad("7000001")
                                .nombres("Luis")
                                .apellidos("Ramos")
                                .rol(1)
                                .usuarioModificacion(1)
                                .build();

                when(usuarioRepository.findById(999)).thenReturn(Optional.empty());
                assertThrows(EntityNotFoundException.class, () -> usuarioService.actualizarUsuario(999, dto));

                Usuario inactivo = new Usuario();
                inactivo.setIdUsuario(23);
                inactivo.setMarcaBaja(true);
                when(usuarioRepository.findById(23)).thenReturn(Optional.of(inactivo));

                IllegalStateException ex = assertThrows(IllegalStateException.class,
                                () -> usuarioService.actualizarUsuario(23, dto));
                assertTrue(ex.getMessage().contains("inactivo"));
        }

        @Test
        void testActualizarUsuario_BloqueaCambioRolOUeEnDirectorTitular() {
                Usuario admin = new Usuario();
                admin.setIdUsuario(1);
                admin.setRol(1);

                Usuario director = new Usuario();
                director.setIdUsuario(24);
                director.setCarnetIdentidad("4000024");
                director.setNombres("Víctor");
                director.setApellidos("Morales");
                director.setRol(4);
                director.setUnidadEducativa(unidadEducativa);
                director.setMarcaBaja(false);

                UsuarioUpdateDTO dto = UsuarioUpdateDTO.builder()
                                .carnetIdentidad("4000024")
                                .nombres("Víctor")
                                .apellidos("Morales")
                                .rol(1)
                                .idUe(null)
                                .usuarioModificacion(1)
                                .build();

                when(usuarioRepository.findById(24)).thenReturn(Optional.of(director));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));
                when(usuarioRepository.existsByCarnetIdentidadAndIdUsuarioNot("4000024", 24)).thenReturn(false);
                when(unidadEducativaRepository.existsByUsuarioDirectorTitularActualAndMarcaBajaFalse(24))
                                .thenReturn(true);

                IllegalStateException ex = assertThrows(IllegalStateException.class,
                                () -> usuarioService.actualizarUsuario(24, dto));
                assertTrue(ex.getMessage().contains("Director Titular"));
                verify(usuarioRepository, never()).save(any());
        }

        @Test
        void testActualizarUsuario_BloqueaCambioUeEnDirectorConActivosEnCustodia() {
                Usuario admin = new Usuario();
                admin.setIdUsuario(1);
                admin.setRol(1);

                Usuario director = new Usuario();
                director.setIdUsuario(25);
                director.setCarnetIdentidad("4000025");
                director.setNombres("Raúl");
                director.setApellidos("Nina");
                director.setRol(4);
                director.setUnidadEducativa(unidadEducativa);
                director.setMarcaBaja(false);

                UsuarioUpdateDTO dto = UsuarioUpdateDTO.builder()
                                .carnetIdentidad("4000025")
                                .nombres("Raúl")
                                .apellidos("Nina")
                                .rol(4)
                                .idUe(200)
                                .usuarioModificacion(1)
                                .build();

                when(usuarioRepository.findById(25)).thenReturn(Optional.of(director));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));
                when(usuarioRepository.existsByCarnetIdentidadAndIdUsuarioNot("4000025", 25)).thenReturn(false);
                when(unidadEducativaRepository.existsByUsuarioDirectorTitularActualAndMarcaBajaFalse(25))
                                .thenReturn(false);
                when(activoFijoRepository.existsByUsuarioCustodioAndMarcaBajaFalse(25)).thenReturn(true);

                IllegalStateException ex = assertThrows(IllegalStateException.class,
                                () -> usuarioService.actualizarUsuario(25, dto));
                assertTrue(ex.getMessage().contains("activos bajo su custodia"));
                verify(usuarioRepository, never()).save(any());
        }

        @Test
        void testActualizarUsuario_BloqueaCambioRolEnDirectorConRelevoAbierto() {
                Usuario admin = new Usuario();
                admin.setIdUsuario(1);
                admin.setRol(1);

                Usuario director = new Usuario();
                director.setIdUsuario(26);
                director.setCarnetIdentidad("4000026");
                director.setNombres("Ramiro");
                director.setApellidos("Quispe");
                director.setRol(4);
                director.setUnidadEducativa(unidadEducativa);
                director.setMarcaBaja(false);

                UsuarioUpdateDTO dto = UsuarioUpdateDTO.builder()
                                .carnetIdentidad("4000026")
                                .nombres("Ramiro")
                                .apellidos("Quispe")
                                .rol(1)
                                .usuarioModificacion(1)
                                .build();

                when(usuarioRepository.findById(26)).thenReturn(Optional.of(director));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));
                when(usuarioRepository.existsByCarnetIdentidadAndIdUsuarioNot("4000026", 26)).thenReturn(false);
                when(unidadEducativaRepository.existsByUsuarioDirectorTitularActualAndMarcaBajaFalse(26))
                                .thenReturn(false);
                when(activoFijoRepository.existsByUsuarioCustodioAndMarcaBajaFalse(26)).thenReturn(false);
                when(relevoCustodiaRepository.existsByDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                                eq(26), eq(List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM", "OBSERVADO_RECHAZADO"))))
                                .thenReturn(true);

                IllegalStateException ex = assertThrows(IllegalStateException.class,
                                () -> usuarioService.actualizarUsuario(26, dto));
                assertTrue(ex.getMessage().contains("Relevo de Custodia abierto"));
                verify(usuarioRepository, never()).save(any());
        }

        @Test
        void testActualizarUsuario_BloqueaAutoCambioDeRolPeroPermiteEditarDatosPropios() {
                Usuario admin = new Usuario();
                admin.setIdUsuario(1);
                admin.setCarnetIdentidad("1000001");
                admin.setNombres("Gonzalo");
                admin.setApellidos("Alarcón");
                admin.setRol(1);
                admin.setContrasenaHash("$2a$10$hashAdmin");
                admin.setMarcaBaja(false);

                UsuarioUpdateDTO dtoCambioRol = UsuarioUpdateDTO.builder()
                                .carnetIdentidad("1000001")
                                .nombres("Gonzalo")
                                .apellidos("Alarcón")
                                .rol(4)
                                .idUe(100)
                                .usuarioModificacion(1)
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));
                when(usuarioRepository.existsByCarnetIdentidadAndIdUsuarioNot("1000001", 1)).thenReturn(false);

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> usuarioService.actualizarUsuario(1, dtoCambioRol));
                assertTrue(ex.getMessage().contains("propio rol"));

                UsuarioUpdateDTO dtoMismoRol = UsuarioUpdateDTO.builder()
                                .carnetIdentidad("1000001")
                                .nombres("Gonzalo Edmundo")
                                .apellidos("Alarcón")
                                .password(null)
                                .rol(1)
                                .usuarioModificacion(1)
                                .build();
                when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

                UsuarioDTO res = usuarioService.actualizarUsuario(1, dtoMismoRol);
                assertEquals("Gonzalo Edmundo", res.getNombres());
                assertEquals(1, res.getRol());
        }

        @Test
        void testActualizarUsuario_DirectorSinUePuedeMantenerNull() {
                Usuario admin = new Usuario();
                admin.setIdUsuario(1);
                admin.setRol(1);

                Usuario directorLibre = new Usuario();
                directorLibre.setIdUsuario(27);
                directorLibre.setCarnetIdentidad("8000027");
                directorLibre.setNombres("Sonia");
                directorLibre.setApellidos("Mamani");
                directorLibre.setRol(4);
                directorLibre.setUnidadEducativa(null);
                directorLibre.setContrasenaHash("$2a$10$hash");
                directorLibre.setMarcaBaja(false);

                UsuarioUpdateDTO dto = UsuarioUpdateDTO.builder()
                                .carnetIdentidad("8000027")
                                .nombres("Sonia Beatriz")
                                .apellidos("Mamani")
                                .password(null)
                                .rol(4)
                                .idUe(null)
                                .usuarioModificacion(1)
                                .build();

                when(usuarioRepository.findById(27)).thenReturn(Optional.of(directorLibre));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));
                when(usuarioRepository.existsByCarnetIdentidadAndIdUsuarioNot("8000027", 27)).thenReturn(false);
                when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

                UsuarioDTO res = usuarioService.actualizarUsuario(27, dto);

                assertEquals("Sonia Beatriz", res.getNombres());
                org.junit.jupiter.api.Assertions.assertNull(res.getIdUe());
                assertEquals(4, res.getRol());
        }

        @Test
        void testListarPersonalApoyoParaUbm_SoloRol1_RetornaVinculadosYLibresYBloqueaOtrosRoles() {
                Usuario admin = new Usuario();
                admin.setIdUsuario(1);
                admin.setRol(1);
                admin.setMarcaBaja(false);

                Usuario dme = new Usuario();
                dme.setIdUsuario(3);
                dme.setRol(3);
                dme.setMarcaBaja(false);

                unidadEducativa.setCodigoSieAcademico("80730100");
                Usuario secVinculada = new Usuario();
                secVinculada.setIdUsuario(51);
                secVinculada.setRol(5);
                secVinculada.setCarnetIdentidad("510001");
                secVinculada.setNombres("Ana");
                secVinculada.setApellidos("Gómez");
                secVinculada.setUnidadEducativa(unidadEducativa);
                secVinculada.setMarcaBaja(false);

                Usuario conserjeLibre = new Usuario();
                conserjeLibre.setIdUsuario(61);
                conserjeLibre.setRol(6);
                conserjeLibre.setCarnetIdentidad("610001");
                conserjeLibre.setNombres("Pedro");
                conserjeLibre.setApellidos("Choque");
                conserjeLibre.setUnidadEducativa(null);
                conserjeLibre.setMarcaBaja(false);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));
                when(usuarioRepository.findById(3)).thenReturn(Optional.of(dme));
                when(usuarioRepository.findByRolInOrderByApellidosAsc(List.of(5, 6)))
                                .thenReturn(List.of(conserjeLibre, secVinculada));

                List<PersonalApoyoDTO> lista = usuarioService.listarPersonalApoyoParaUbm(1);
                assertEquals(2, lista.size());
                org.junit.jupiter.api.Assertions.assertNull(lista.get(0).getIdUe());
                assertEquals(100, lista.get(1).getIdUe());
                assertEquals("80730100", lista.get(1).getCodigoSieAcademico());

                assertThrows(SecurityException.class, () -> usuarioService.listarPersonalApoyoParaUbm(3));
                assertThrows(SecurityException.class, () -> usuarioService.listarPersonalApoyoParaUbm(null));
        }

        @Test
        void testActualizarPersonalApoyoParaUbm_TrasladoUeAUeBYPasswordOpcional_RegistraAuditoria() {
                Usuario admin = new Usuario();
                admin.setIdUsuario(1);
                admin.setRol(1);
                admin.setMarcaBaja(false);

                UnidadEducativa ueDestino = new UnidadEducativa();
                ueDestino.setIdUe(200);
                ueDestino.setNombreColegio("U.E. Copacabana");
                ueDestino.setCodigoSieAcademico("80730200");
                ueDestino.setMarcaBaja(false);

                Usuario secretaria = new Usuario();
                secretaria.setIdUsuario(51);
                secretaria.setRol(5);
                secretaria.setCarnetIdentidad("510001");
                secretaria.setNombres("Ana");
                secretaria.setApellidos("Gómez");
                secretaria.setContrasenaHash("$2a$10$hashOriginal");
                secretaria.setUnidadEducativa(unidadEducativa);
                secretaria.setMarcaBaja(false);

                PersonalApoyoUpdateDTO dto = PersonalApoyoUpdateDTO.builder()
                                .carnetIdentidad(" 510001 LP ")
                                .nombres(" Ana María ")
                                .apellidos(" Gómez Flores ")
                                .password("")
                                .rol(5)
                                .idUe(200)
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));
                when(usuarioRepository.findById(51)).thenReturn(Optional.of(secretaria));
                when(usuarioRepository.existsByCarnetIdentidadAndIdUsuarioNot("510001 LP", 51)).thenReturn(false);
                when(unidadEducativaRepository.findById(200)).thenReturn(Optional.of(ueDestino));
                when(usuarioRepository.findFirstByRolAndUnidadEducativa_IdUeAndMarcaBajaFalseAndIdUsuarioNot(5, 200,
                                51))
                                .thenReturn(Optional.empty());
                when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

                PersonalApoyoDTO res = usuarioService.actualizarPersonalApoyoParaUbm(51, dto, 1);

                assertEquals("510001 LP", res.getCarnetIdentidad());
                assertEquals("Ana María", res.getNombres());
                assertEquals(200, res.getIdUe());
                assertEquals("80730200", res.getCodigoSieAcademico());
                assertEquals("$2a$10$hashOriginal", secretaria.getContrasenaHash());
                verify(passwordEncoder, never()).encode(any());

                ArgumentCaptor<BitacoraCreateDTO> cap = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
                verify(bitacoraAuditoriaService).registrarEvento(cap.capture());
                assertEquals("TRASLADO_PERSONAL_APOYO", cap.getValue().getAccionRealizada());
                assertEquals("usuarios", cap.getValue().getTablaAfectada());
                assertEquals(51, cap.getValue().getIdRegistroAfectado());
                assertTrue(cap.getValue().getDetalleCambio().contains("U.E. Copacabana"));
        }

        @Test
        void testActualizarPersonalApoyoParaUbm_BloqueaCupoOcupadoConNombreYCiDelOcupante() {
                Usuario admin = new Usuario();
                admin.setIdUsuario(1);
                admin.setRol(1);
                admin.setMarcaBaja(false);

                UnidadEducativa ueDestino = new UnidadEducativa();
                ueDestino.setIdUe(200);
                ueDestino.setNombreColegio("U.E. Copacabana");
                ueDestino.setMarcaBaja(false);

                Usuario secretaria = new Usuario();
                secretaria.setIdUsuario(51);
                secretaria.setRol(5);
                secretaria.setCarnetIdentidad("510001");
                secretaria.setUnidadEducativa(unidadEducativa);
                secretaria.setMarcaBaja(false);

                Usuario ocupante = new Usuario();
                ocupante.setIdUsuario(59);
                ocupante.setCarnetIdentidad("590099 LP");
                ocupante.setNombres("Rosa");
                ocupante.setApellidos("Paredes");
                ocupante.setRol(5);

                PersonalApoyoUpdateDTO dto = PersonalApoyoUpdateDTO.builder()
                                .carnetIdentidad("510001")
                                .nombres("Ana")
                                .apellidos("Gómez")
                                .rol(5)
                                .idUe(200)
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));
                when(usuarioRepository.findById(51)).thenReturn(Optional.of(secretaria));
                when(usuarioRepository.existsByCarnetIdentidadAndIdUsuarioNot("510001", 51)).thenReturn(false);
                when(unidadEducativaRepository.findById(200)).thenReturn(Optional.of(ueDestino));
                when(usuarioRepository.findFirstByRolAndUnidadEducativa_IdUeAndMarcaBajaFalseAndIdUsuarioNot(5, 200,
                                51))
                                .thenReturn(Optional.of(ocupante));

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> usuarioService.actualizarPersonalApoyoParaUbm(51, dto, 1));
                assertTrue(ex.getMessage().contains("Rosa Paredes"));
                assertTrue(ex.getMessage().contains("590099 LP"));
                verify(usuarioRepository, never()).save(any());
        }

        @Test
        void testActualizarPersonalApoyoParaUbm_DesvincularOEditarLibreConNuevaPasswordBCrypt() {
                Usuario admin = new Usuario();
                admin.setIdUsuario(1);
                admin.setRol(1);
                admin.setMarcaBaja(false);

                Usuario conserjeLibre = new Usuario();
                conserjeLibre.setIdUsuario(62);
                conserjeLibre.setRol(6);
                conserjeLibre.setCarnetIdentidad("620002");
                conserjeLibre.setNombres("Luis");
                conserjeLibre.setApellidos("Quispe");
                conserjeLibre.setContrasenaHash("$2a$10$viejo");
                conserjeLibre.setUnidadEducativa(null);
                conserjeLibre.setMarcaBaja(false);

                PersonalApoyoUpdateDTO dto = PersonalApoyoUpdateDTO.builder()
                                .carnetIdentidad("620002")
                                .nombres("Luis Alberto")
                                .apellidos("Quispe")
                                .password("ClaveNueva99!")
                                .rol(5)
                                .idUe(null)
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));
                when(usuarioRepository.findById(62)).thenReturn(Optional.of(conserjeLibre));
                when(usuarioRepository.existsByCarnetIdentidadAndIdUsuarioNot("620002", 62)).thenReturn(false);
                when(passwordEncoder.encode("ClaveNueva99!")).thenReturn("$2a$10$nuevoBCrypt");
                when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

                PersonalApoyoDTO res = usuarioService.actualizarPersonalApoyoParaUbm(62, dto, 1);
                assertEquals(5, res.getRol());
                org.junit.jupiter.api.Assertions.assertNull(res.getIdUe());
                assertEquals("$2a$10$nuevoBCrypt", conserjeLibre.getContrasenaHash());
        }

        @Test
        void testActualizarPersonalApoyoParaUbm_BloqueaPromocionFueraDe5Y6YCuentaInactivaYUeInactiva() {
                Usuario admin = new Usuario();
                admin.setIdUsuario(1);
                admin.setRol(1);
                admin.setMarcaBaja(false);

                Usuario secretaria = new Usuario();
                secretaria.setIdUsuario(51);
                secretaria.setRol(5);
                secretaria.setCarnetIdentidad("510001");
                secretaria.setMarcaBaja(false);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));
                when(usuarioRepository.findById(51)).thenReturn(Optional.of(secretaria));

                // 1) Promoción prohibida a Rol 1 o Rol 4
                for (int rolProhibido : List.of(1, 3, 4)) {
                        PersonalApoyoUpdateDTO dtoRol = PersonalApoyoUpdateDTO.builder()
                                        .carnetIdentidad("510001").nombres("Ana").apellidos("Gómez").rol(rolProhibido)
                                        .build();
                        assertThrows(IllegalArgumentException.class,
                                        () -> usuarioService.actualizarPersonalApoyoParaUbm(51, dtoRol, 1));
                }

                // 2) U.E. destino dada de baja
                UnidadEducativa ueBaja = new UnidadEducativa();
                ueBaja.setIdUe(300);
                ueBaja.setNombreColegio("U.E. Cerrada");
                ueBaja.setMarcaBaja(true);
                when(usuarioRepository.existsByCarnetIdentidadAndIdUsuarioNot("510001", 51)).thenReturn(false);
                when(unidadEducativaRepository.findById(300)).thenReturn(Optional.of(ueBaja));
                PersonalApoyoUpdateDTO dtoUeBaja = PersonalApoyoUpdateDTO.builder()
                                .carnetIdentidad("510001").nombres("Ana").apellidos("Gómez").rol(5).idUe(300).build();
                assertThrows(IllegalArgumentException.class,
                                () -> usuarioService.actualizarPersonalApoyoParaUbm(51, dtoUeBaja, 1));

                // 3) Funcionario inactivo (marcaBaja = true)
                secretaria.setMarcaBaja(true);
                PersonalApoyoUpdateDTO dtoInactivo = PersonalApoyoUpdateDTO.builder()
                                .carnetIdentidad("510001").nombres("Ana").apellidos("Gómez").rol(5).build();
                assertThrows(IllegalStateException.class,
                                () -> usuarioService.actualizarPersonalApoyoParaUbm(51, dtoInactivo, 1));
        }

        @Test
        void testListarUsuariosPorJurisdiccion_IncluirInactivosTrueVsFalse() {
                Usuario activo = new Usuario();
                activo.setIdUsuario(1);
                activo.setRol(1);
                activo.setMarcaBaja(false);

                Usuario inactivo = new Usuario();
                inactivo.setIdUsuario(2);
                inactivo.setRol(4);
                inactivo.setMarcaBaja(true);

                when(usuarioRepository.findByRolInAndMarcaBajaFalseOrderByApellidosAsc(List.of(1, 4)))
                                .thenReturn(List.of(activo));
                when(usuarioRepository.findByRolInOrderByApellidosAsc(List.of(1, 4)))
                                .thenReturn(List.of(activo, inactivo));

                List<UsuarioDTO> soloActivos = usuarioService.listarUsuariosPorJurisdiccion(1, 1, null, false);
                List<UsuarioDTO> conInactivos = usuarioService.listarUsuariosPorJurisdiccion(1, 1, null, true);

                assertEquals(1, soloActivos.size());
                assertEquals(2, conInactivos.size());
                assertTrue(conInactivos.get(1).getMarcaBaja());
        }

        @Test
        void testDarBajaLogica_BloqueaAutoBajaParaUbmYDme() {
                Usuario admin = new Usuario();
                admin.setIdUsuario(1);
                admin.setRol(1);
                admin.setMarcaBaja(false);

                Usuario dme = new Usuario();
                dme.setIdUsuario(3);
                dme.setRol(3);
                dme.setMarcaBaja(false);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));
                when(usuarioRepository.findById(3)).thenReturn(Optional.of(dme));

                IllegalArgumentException exAdmin = assertThrows(IllegalArgumentException.class,
                                () -> usuarioService.darBajaLogica(1, 1));
                assertTrue(exAdmin.getMessage().contains("propia cuenta"));

                IllegalArgumentException exDme = assertThrows(IllegalArgumentException.class,
                                () -> usuarioService.darBajaLogica(3, 3));
                assertTrue(exDme.getMessage().contains("propia cuenta"));

                verify(usuarioRepository, never()).save(any());
        }

        @Test
        void testDarBajaLogica_DirectorConTitularidadActivosORelevoBloqueado_YDirectorLibrePermitido() {
                Usuario admin = new Usuario();
                admin.setIdUsuario(1);
                admin.setRol(1);

                Usuario director = new Usuario();
                director.setIdUsuario(40);
                director.setCarnetIdentidad("4000040");
                director.setNombres("Carlos");
                director.setApellidos("Mendoza");
                director.setRol(4);
                director.setUnidadEducativa(unidadEducativa);
                director.setMarcaBaja(false);

                when(usuarioRepository.findById(40)).thenReturn(Optional.of(director));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));

                // 1) Titular activo -> bloqueado y NO limpia usuarioDirectorTitularActual
                when(unidadEducativaRepository.existsByUsuarioDirectorTitularActualAndMarcaBajaFalse(40))
                                .thenReturn(true);
                assertThrows(IllegalStateException.class, () -> usuarioService.darBajaLogica(40, 1));

                // 2) Con activos en custodia -> bloqueado
                when(unidadEducativaRepository.existsByUsuarioDirectorTitularActualAndMarcaBajaFalse(40))
                                .thenReturn(false);
                when(activoFijoRepository.existsByUsuarioCustodioAndMarcaBajaFalse(40)).thenReturn(true);
                assertThrows(IllegalStateException.class, () -> usuarioService.darBajaLogica(40, 1));

                // 3) En relevo abierto -> bloqueado
                when(activoFijoRepository.existsByUsuarioCustodioAndMarcaBajaFalse(40)).thenReturn(false);
                when(relevoCustodiaRepository.existsByDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                                eq(40), eq(List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM", "OBSERVADO_RECHAZADO"))))
                                .thenReturn(true);
                assertThrows(IllegalStateException.class, () -> usuarioService.darBajaLogica(40, 1));

                // 4) Director libre (sin titularidad, sin activos, sin relevo) -> permitido
                when(relevoCustodiaRepository.existsByDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                                eq(40), eq(List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM", "OBSERVADO_RECHAZADO"))))
                                .thenReturn(false);
                when(relevoCustodiaRepository.existsByDirectorEntrante_IdUsuarioAndEstadoRelevoIn(
                                eq(40), eq(List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM", "OBSERVADO_RECHAZADO"))))
                                .thenReturn(false);

                usuarioService.darBajaLogica(40, 1);
                assertTrue(director.getMarcaBaja());
                verify(unidadEducativaRepository, never()).save(any());

                ArgumentCaptor<BitacoraCreateDTO> cap = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
                verify(bitacoraAuditoriaService).registrarEvento(cap.capture());
                assertEquals("BAJA_USUARIO", cap.getValue().getAccionRealizada());
                assertEquals("usuarios", cap.getValue().getTablaAfectada());
                assertEquals(40, cap.getValue().getIdRegistroAfectado());
                assertTrue(cap.getValue().getDetalleCambio().contains("Carlos Mendoza"));
                assertTrue(cap.getValue().getDetalleCambio().contains("4000040"));
        }

        @Test
        void testDarBajaYReactivarPersonalApoyoParaUbm_YBloqueoPorCupoOcupadoConNombreYCi() {
                Usuario admin = new Usuario();
                admin.setIdUsuario(1);
                admin.setRol(1);
                admin.setMarcaBaja(false);

                Usuario secretaria = new Usuario();
                secretaria.setIdUsuario(51);
                secretaria.setCarnetIdentidad("510001 LP");
                secretaria.setNombres("Ana");
                secretaria.setApellidos("Gómez");
                secretaria.setRol(5);
                secretaria.setUnidadEducativa(unidadEducativa);
                secretaria.setMarcaBaja(false);

                Usuario ocupante = new Usuario();
                ocupante.setIdUsuario(52);
                ocupante.setCarnetIdentidad("520099 LP");
                ocupante.setNombres("Lucía");
                ocupante.setApellidos("Vargas");
                ocupante.setRol(5);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));
                when(usuarioRepository.findById(51)).thenReturn(Optional.of(secretaria));

                // Baja lógica exitosa
                usuarioService.darBajaPersonalApoyoParaUbm(51, 1);
                assertTrue(secretaria.getMarcaBaja());

                // Reactivación bloqueada si U.E. ocupada -> devuelve nombre y CI del ocupante
                when(usuarioRepository.findFirstByRolAndUnidadEducativa_IdUeAndMarcaBajaFalseAndIdUsuarioNot(5, 100,
                                51))
                                .thenReturn(Optional.of(ocupante));
                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> usuarioService.reactivarPersonalApoyoParaUbm(51, 1));
                assertTrue(ex.getMessage().contains("Lucía Vargas"));
                assertTrue(ex.getMessage().contains("520099 LP"));

                // Reactivación exitosa cuando el cupo está libre
                when(usuarioRepository.findFirstByRolAndUnidadEducativa_IdUeAndMarcaBajaFalseAndIdUsuarioNot(5, 100,
                                51))
                                .thenReturn(Optional.empty());
                usuarioService.reactivarPersonalApoyoParaUbm(51, 1);
                assertFalse(secretaria.getMarcaBaja());
        }

        @Test
        void testRegistrarUsuario_RegistraBitacoraLegibleConTablaUsuariosYDetalle() {
                Usuario admin = new Usuario();
                admin.setIdUsuario(1);
                admin.setRol(1);

                UsuarioCreateDTO dto = UsuarioCreateDTO.builder()
                                .carnetIdentidad("9000099")
                                .nombres("Sofía")
                                .apellidos("Paredes")
                                .password("Clave2026*")
                                .rol(1)
                                .usuarioCreacion(1)
                                .build();

                when(usuarioRepository.existsByCarnetIdentidad("9000099")).thenReturn(false);
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));
                when(passwordEncoder.encode("Clave2026*")).thenReturn("$2a$10$hash");
                when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
                        Usuario u = inv.getArgument(0);
                        u.setIdUsuario(88);
                        return u;
                });

                usuarioService.registrarUsuario(dto);

                ArgumentCaptor<BitacoraCreateDTO> cap = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
                verify(bitacoraAuditoriaService).registrarEvento(cap.capture());
                assertEquals("CREACION_USUARIO", cap.getValue().getAccionRealizada());
                assertEquals("usuarios", cap.getValue().getTablaAfectada());
                assertEquals(88, cap.getValue().getIdRegistroAfectado());
                assertTrue(cap.getValue().getDetalleCambio().contains("Sofía Paredes"));
                assertTrue(cap.getValue().getDetalleCambio().contains("9000099"));
                assertTrue(cap.getValue().getDetalleCambio().contains("Administrador UBM"));
        }

        @Test
        void testAutenticar_DirectorSinUe_CompletaLoginSinNullPointerException() {
                Usuario directorSinUe = new Usuario();
                directorSinUe.setIdUsuario(120);
                directorSinUe.setCarnetIdentidad("9991122");
                directorSinUe.setNombres("Roberto");
                directorSinUe.setApellidos("Quispe");
                directorSinUe.setRol(4);
                directorSinUe.setContrasenaHash("$2a$10$hashedPassword");
                directorSinUe.setUnidadEducativa(null);
                directorSinUe.setMarcaBaja(false);

                LoginRequestDTO dto = LoginRequestDTO.builder()
                                .carnetIdentidad("9991122")
                                .password("123456")
                                .build();

                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("9991122"))
                                .thenReturn(Optional.of(directorSinUe));
                when(passwordEncoder.matches("123456", "$2a$10$hashedPassword")).thenReturn(true);
                when(jwtService.generarToken(directorSinUe)).thenReturn("jwt.sin.ue");

                AuthResponseDTO resp = usuarioService.autenticar(dto, "127.0.0.1");

                assertNotNull(resp);
                assertEquals(120, resp.getIdUsuario());
                assertEquals(4, resp.getRol());
                org.junit.jupiter.api.Assertions.assertNull(resp.getIdUe());
                org.junit.jupiter.api.Assertions.assertNull(resp.getNombreColegio());
                assertEquals("jwt.sin.ue", resp.getToken());
        }

        @Test
        void testAutenticarPasswordInvalido_Retorna401YRegistraIntentoFallidoSinPassword() {
                LoginRequestDTO dto = LoginRequestDTO.builder()
                                .carnetIdentidad("1234567")
                                .password("ClaveSecretaIncorrecta!")
                                .build();

                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("1234567"))
                                .thenReturn(Optional.of(usuario));
                when(passwordEncoder.matches("ClaveSecretaIncorrecta!", "$2a$10$hashedPassword")).thenReturn(false);

                ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                                () -> usuarioService.autenticar(dto, "190.181.20.30"));

                assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
                assertEquals("Credenciales inválidas", ex.getReason());

                ArgumentCaptor<BitacoraCreateDTO> captor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
                verify(bitacoraAuditoriaService).registrarEvento(captor.capture());
                BitacoraCreateDTO evento = captor.getValue();
                assertEquals("INTENTO_LOGIN_FALLIDO", evento.getAccionRealizada());
                assertEquals("usuarios", evento.getTablaAfectada());
                assertEquals("190.181.20.30", evento.getIpOrigen());
                assertEquals(1, evento.getIdUsuario());
                assertTrue(evento.getDetalleCambio().contains("1234567"));
                assertFalse(evento.getDetalleCambio().contains("ClaveSecretaIncorrecta!"));
        }

        @Test
        void testAutenticarUsuarioInexistenteOInactivo_Retorna401YRegistraIntentoFallido() {
                LoginRequestDTO dto = LoginRequestDTO.builder()
                                .carnetIdentidad("9999999")
                                .password("CualquierClave123")
                                .build();

                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("9999999")).thenReturn(Optional.empty());

                ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                                () -> usuarioService.autenticar(dto, "10.10.10.55"));

                assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
                assertEquals("Credenciales inválidas", ex.getReason());

                ArgumentCaptor<BitacoraCreateDTO> captor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
                verify(bitacoraAuditoriaService).registrarEvento(captor.capture());
                BitacoraCreateDTO evento = captor.getValue();
                assertEquals("INTENTO_LOGIN_FALLIDO", evento.getAccionRealizada());
                assertEquals("usuarios", evento.getTablaAfectada());
                org.junit.jupiter.api.Assertions.assertNull(evento.getIdUsuario());
                assertEquals("10.10.10.55", evento.getIpOrigen());
                assertTrue(evento.getDetalleCambio().contains("9999999"));
                assertFalse(evento.getDetalleCambio().contains("CualquierClave123"));
        }

        @Test
        void testAutenticarExitoso_RegistraBitacoraConTablaUsuariosYDetalleLegible() {
                LoginRequestDTO dto = LoginRequestDTO.builder()
                                .carnetIdentidad("1234567")
                                .password("password123")
                                .build();

                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("1234567"))
                                .thenReturn(Optional.of(usuario));
                when(passwordEncoder.matches("password123", "$2a$10$hashedPassword")).thenReturn(true);
                when(jwtService.generarToken(usuario)).thenReturn("jwt.ok");

                usuarioService.autenticar(dto, "190.181.1.10");

                ArgumentCaptor<BitacoraCreateDTO> captor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
                verify(bitacoraAuditoriaService).registrarEvento(captor.capture());
                BitacoraCreateDTO evento = captor.getValue();
                assertEquals("INICIO_SESION", evento.getAccionRealizada());
                assertEquals("usuarios", evento.getTablaAfectada());
                assertEquals(1, evento.getIdRegistroAfectado());
                assertEquals("190.181.1.10", evento.getIpOrigen());
                assertTrue(evento.getDetalleCambio().contains("1234567"));
        }

        @Test
        void testValidarToken_UsuarioDadoDeBaja_RetornaInvalido() {
                usuario.setMarcaBaja(true);
                Claims claims = mock(Claims.class);
                when(claims.get("idUsuario", Integer.class)).thenReturn(1);

                when(jwtService.validarToken("token.baja")).thenReturn(true);
                when(jwtService.extraerClaims("token.baja")).thenReturn(claims);
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario));

                TokenValidacionDTO result = usuarioService.validarToken("token.baja");

                assertFalse(result.isValido());
                assertTrue(result.getMensaje().toLowerCase().contains("inactivo")
                                || result.getMensaje().toLowerCase().contains("baja"));
        }

        @Test
        void testAutenticar_DetectaRequiereCambioPasswordCon123456YFalseConOtraClave() {
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("1234567"))
                                .thenReturn(Optional.of(usuario));
                when(jwtService.generarToken(usuario)).thenReturn("jwt.ok");

                when(passwordEncoder.matches("123456", "$2a$10$hashedPassword")).thenReturn(true);
                AuthResponseDTO conDefecto = usuarioService.autenticar(LoginRequestDTO.builder()
                                .carnetIdentidad("1234567")
                                .password("123456")
                                .build());
                assertEquals(Boolean.TRUE, conDefecto.getRequiereCambioPassword());

                when(passwordEncoder.matches("ClaveSegura2026!", "$2a$10$hashedPassword")).thenReturn(true);
                AuthResponseDTO conPersonalizada = usuarioService.autenticar(LoginRequestDTO.builder()
                                .carnetIdentidad("1234567")
                                .password("ClaveSegura2026!")
                                .build());
                assertEquals(Boolean.FALSE, conPersonalizada.getRequiereCambioPassword());
        }

        @Test
        void testCambiarMiContrasena_ExitosoActualizaHashYRegistraBitacoraSinExponerClave() {
                CambioContrasenaDTO dto = CambioContrasenaDTO.builder()
                                .passwordActual("ClaveAnterior#99")
                                .passwordNueva("MiNuevaClave#2026")
                                .confirmacionPassword("MiNuevaClave#2026")
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario));
                when(passwordEncoder.matches("ClaveAnterior#99", "$2a$10$hashedPassword")).thenReturn(true);
                when(passwordEncoder.encode("MiNuevaClave#2026")).thenReturn("$2a$10$nuevoHashSeguro");

                usuarioService.cambiarMiContrasena(1, dto);

                assertEquals("$2a$10$nuevoHashSeguro", usuario.getContrasenaHash());
                assertEquals(1, usuario.getUsuarioModificacion());
                assertNotNull(usuario.getFechaModificacion());
                verify(usuarioRepository).save(usuario);

                ArgumentCaptor<BitacoraCreateDTO> captor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
                verify(bitacoraAuditoriaService).registrarEvento(captor.capture());
                BitacoraCreateDTO evento = captor.getValue();
                assertEquals("CAMBIO_CONTRASENA_PROPIA", evento.getAccionRealizada());
                assertEquals("usuarios", evento.getTablaAfectada());
                assertEquals(1, evento.getIdRegistroAfectado());
                assertFalse(evento.getDetalleCambio().contains("MiNuevaClave#2026"));
                assertFalse(evento.getDetalleCambio().contains("ClaveAnterior#99"));
        }

        @Test
        void testCambiarMiContrasena_RechazaActualIncorrectaClave123456LongitudCortaYConfirmacion() {
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario));

                // 1. Contraseña actual incorrecta
                when(passwordEncoder.matches("equivocada", "$2a$10$hashedPassword")).thenReturn(false);
                assertThrows(IllegalArgumentException.class, () -> usuarioService.cambiarMiContrasena(1,
                                CambioContrasenaDTO.builder()
                                                .passwordActual("equivocada")
                                                .passwordNueva("ClaveValida99")
                                                .confirmacionPassword("ClaveValida99")
                                                .build()));

                // 2. Nueva contraseña igual a "123456"
                when(passwordEncoder.matches("ActualValida1", "$2a$10$hashedPassword")).thenReturn(true);
                assertThrows(IllegalArgumentException.class, () -> usuarioService.cambiarMiContrasena(1,
                                CambioContrasenaDTO.builder()
                                                .passwordActual("ActualValida1")
                                                .passwordNueva("123456")
                                                .confirmacionPassword("123456")
                                                .build()));

                // 3. Longitud menor a 6 caracteres
                assertThrows(IllegalArgumentException.class, () -> usuarioService.cambiarMiContrasena(1,
                                CambioContrasenaDTO.builder()
                                                .passwordActual("ActualValida1")
                                                .passwordNueva("abc12")
                                                .confirmacionPassword("abc12")
                                                .build()));

                // 4. Confirmación no coincide
                assertThrows(IllegalArgumentException.class, () -> usuarioService.cambiarMiContrasena(1,
                                CambioContrasenaDTO.builder()
                                                .passwordActual("ActualValida1")
                                                .passwordNueva("ClaveValida99")
                                                .confirmacionPassword("OtraDistinta88")
                                                .build()));

                // 5. Igual a la actual
                assertThrows(IllegalArgumentException.class, () -> usuarioService.cambiarMiContrasena(1,
                                CambioContrasenaDTO.builder()
                                                .passwordActual("ActualValida1")
                                                .passwordNueva("ActualValida1")
                                                .confirmacionPassword("ActualValida1")
                                                .build()));

                verify(usuarioRepository, never()).save(any());
        }

        @Test
        void testValidarToken_ReflejaRolYDesvinculacionActualDesdeBdNoDesdeClaimsViejos() {
                Claims claims = mock(Claims.class);
                when(claims.get("idUsuario", Integer.class)).thenReturn(51);

                Usuario desvinculado = new Usuario();
                desvinculado.setIdUsuario(51);
                desvinculado.setCarnetIdentidad("5100051");
                desvinculado.setNombres("Rosa");
                desvinculado.setApellidos("Paredes");
                desvinculado.setRol(6); // Rol actualizado en BD
                desvinculado.setUnidadEducativa(null); // Desvinculada en BD
                desvinculado.setMarcaBaja(false);

                when(jwtService.validarToken("token.viejo")).thenReturn(true);
                when(jwtService.extraerClaims("token.viejo")).thenReturn(claims);
                when(usuarioRepository.findById(51)).thenReturn(Optional.of(desvinculado));

                TokenValidacionDTO res = usuarioService.validarToken("token.viejo");

                assertTrue(res.isValido());
                assertEquals(6, res.getRol());
                org.junit.jupiter.api.Assertions.assertNull(res.getIdUe());
                assertEquals("5100051", res.getCarnetIdentidad());
        }

        @Test
        void testRoles5Y6_RechazadosConSecurityExceptionEnRegistrarBajaYReactivar() {
                Usuario secretaria = new Usuario();
                secretaria.setIdUsuario(50);
                secretaria.setRol(5);
                secretaria.setMarcaBaja(false);

                Usuario conserje = new Usuario();
                conserje.setIdUsuario(60);
                conserje.setRol(6);
                conserje.setMarcaBaja(false);

                Usuario objetivo = new Usuario();
                objetivo.setIdUsuario(1);
                objetivo.setRol(1);
                objetivo.setMarcaBaja(false);

                when(usuarioRepository.findById(50)).thenReturn(Optional.of(secretaria));
                when(usuarioRepository.findById(60)).thenReturn(Optional.of(conserje));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(objetivo));
                when(usuarioRepository.existsByCarnetIdentidad("9900011")).thenReturn(false);

                UsuarioCreateDTO createDto = UsuarioCreateDTO.builder()
                                .carnetIdentidad("9900011")
                                .nombres("Intento")
                                .apellidos("Escalada")
                                .password("ClaveValida1!")
                                .rol(1)
                                .usuarioCreacion(50)
                                .build();

                assertThrows(SecurityException.class, () -> usuarioService.registrarUsuario(createDto));

                createDto.setUsuarioCreacion(60);
                assertThrows(SecurityException.class, () -> usuarioService.registrarUsuario(createDto));

                assertThrows(SecurityException.class, () -> usuarioService.darBajaLogica(1, 50));
                assertThrows(SecurityException.class, () -> usuarioService.darBajaLogica(1, 60));
                assertThrows(SecurityException.class, () -> usuarioService.reactivarUsuario(1, 50));
                assertThrows(SecurityException.class, () -> usuarioService.reactivarUsuario(1, 60));

                verify(usuarioRepository, never()).save(any());
        }

        @Test
        void testDirectorSaliente_RechazadoConSecurityExceptionEnRegistrarYActualizarUsuario() {
                Usuario dirSaliente = new Usuario();
                dirSaliente.setIdUsuario(44);
                dirSaliente.setRol(4);
                dirSaliente.setUnidadEducativa(unidadEducativa);
                dirSaliente.setMarcaBaja(false);

                Usuario secretaria = new Usuario();
                secretaria.setIdUsuario(55);
                secretaria.setCarnetIdentidad("5500055");
                secretaria.setNombres("Laura");
                secretaria.setApellidos("Vargas");
                secretaria.setRol(5);
                secretaria.setUnidadEducativa(unidadEducativa);
                secretaria.setMarcaBaja(false);

                when(usuarioRepository.findById(44)).thenReturn(Optional.of(dirSaliente));
                when(usuarioRepository.findById(55)).thenReturn(Optional.of(secretaria));
                when(usuarioRepository.existsByCarnetIdentidad("5500099")).thenReturn(false);
                when(usuarioRepository.existsByCarnetIdentidadAndIdUsuarioNot("5500055", 55)).thenReturn(false);
                when(relevoCustodiaRepository.existsByDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                                eq(44), eq(List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM", "OBSERVADO_RECHAZADO"))))
                                .thenReturn(true);

                UsuarioCreateDTO createDto = UsuarioCreateDTO.builder()
                                .carnetIdentidad("5500099")
                                .nombres("Nueva")
                                .apellidos("Secretaria")
                                .password("ClaveValida1!")
                                .rol(5)
                                .idUe(100)
                                .usuarioCreacion(44)
                                .build();

                assertThrows(SecurityException.class, () -> usuarioService.registrarUsuario(createDto));

                UsuarioUpdateDTO updateDto = UsuarioUpdateDTO.builder()
                                .carnetIdentidad("5500055")
                                .nombres("Laura Editada")
                                .apellidos("Vargas")
                                .rol(5)
                                .idUe(100)
                                .usuarioModificacion(44)
                                .build();

                assertThrows(SecurityException.class, () -> usuarioService.actualizarUsuario(55, updateDto));
                verify(usuarioRepository, never()).save(any());
        }

        @Test
        void testRegistrarUsuario_AplicaTrimEnCiYRechazaDuplicadoFantasmaConEspacios() {
                when(usuarioRepository.existsByCarnetIdentidad("4000001")).thenReturn(true);

                UsuarioCreateDTO dtoDuplicado = UsuarioCreateDTO.builder()
                                .carnetIdentidad(" 4000001 ")
                                .nombres("  Maria  ")
                                .apellidos("  Lopez  ")
                                .password("ClaveValida1!")
                                .rol(1)
                                .build();

                assertThrows(IllegalArgumentException.class, () -> usuarioService.registrarUsuario(dtoDuplicado));

                when(usuarioRepository.existsByCarnetIdentidad("4000088")).thenReturn(false);
                when(passwordEncoder.encode("ClaveValida1!")).thenReturn("$2a$10$hash");
                when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
                        Usuario u = inv.getArgument(0);
                        u.setIdUsuario(88);
                        return u;
                });

                UsuarioCreateDTO dtoNuevo = UsuarioCreateDTO.builder()
                                .carnetIdentidad("  4000088  ")
                                .nombres("  Pedro  ")
                                .apellidos("  Salazar  ")
                                .password("ClaveValida1!")
                                .rol(1)
                                .build();

                UsuarioDTO creado = usuarioService.registrarUsuario(dtoNuevo);
                assertEquals("4000088", creado.getCarnetIdentidad());
                assertEquals("Pedro", creado.getNombres());
                assertEquals("Salazar", creado.getApellidos());
        }

        @Test
        void testPasswordsConEspaciosEnBordesOSoloEspacios_RechazadosEnCambioRegistroYEdicion() {
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario));
                when(passwordEncoder.matches("ActualValida1", "$2a$10$hashedPassword")).thenReturn(true);

                // cambiarMiContrasena: " 123456 ", " " y " ClaveValida "
                assertThrows(IllegalArgumentException.class, () -> usuarioService.cambiarMiContrasena(1,
                                CambioContrasenaDTO.builder()
                                                .passwordActual("ActualValida1")
                                                .passwordNueva(" 123456 ")
                                                .confirmacionPassword(" 123456 ")
                                                .build()));
                assertThrows(IllegalArgumentException.class, () -> usuarioService.cambiarMiContrasena(1,
                                CambioContrasenaDTO.builder()
                                                .passwordActual("ActualValida1")
                                                .passwordNueva("      ")
                                                .confirmacionPassword("      ")
                                                .build()));
                assertThrows(IllegalArgumentException.class, () -> usuarioService.cambiarMiContrasena(1,
                                CambioContrasenaDTO.builder()
                                                .passwordActual("ActualValida1")
                                                .passwordNueva(" ClaveValida ")
                                                .confirmacionPassword(" ClaveValida ")
                                                .build()));

                // registrarUsuario: espacios en bordes
                assertThrows(IllegalArgumentException.class, () -> usuarioService.registrarUsuario(
                                UsuarioCreateDTO.builder()
                                                .carnetIdentidad("7770001")
                                                .nombres("Test")
                                                .apellidos("User")
                                                .password(" Clave123 ")
                                                .rol(1)
                                                .build()));

                // actualizarUsuario (PUT): solo espacios (" ") NO se ignora, lanza
                // IllegalArgumentException
                when(usuarioRepository.existsByCarnetIdentidadAndIdUsuarioNot("1234567", 1)).thenReturn(false);
                assertThrows(IllegalArgumentException.class, () -> usuarioService.actualizarUsuario(1,
                                UsuarioUpdateDTO.builder()
                                                .carnetIdentidad("1234567")
                                                .nombres("Juan")
                                                .apellidos("Pérez")
                                                .password("      ")
                                                .rol(4)
                                                .idUe(100)
                                                .usuarioModificacion(1)
                                                .build()));

                verify(usuarioRepository, never()).save(any());
        }

        @Test
        void testDirectorConRelevoObservadoRechazado_BloqueaCambioRolYBajaLogica() {
                Usuario admin = new Usuario();
                admin.setIdUsuario(1);
                admin.setRol(1);
                admin.setMarcaBaja(false);

                Usuario director = new Usuario();
                director.setIdUsuario(29);
                director.setCarnetIdentidad("4000029");
                director.setNombres("Oscar");
                director.setApellidos("Nina");
                director.setRol(4);
                director.setMarcaBaja(false);

                List<String> estados = List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM", "OBSERVADO_RECHAZADO");
                when(usuarioRepository.findById(29)).thenReturn(Optional.of(director));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));
                when(usuarioRepository.existsByCarnetIdentidadAndIdUsuarioNot("4000029", 29)).thenReturn(false);
                when(unidadEducativaRepository.existsByUsuarioDirectorTitularActualAndMarcaBajaFalse(29))
                                .thenReturn(false);
                when(activoFijoRepository.existsByUsuarioCustodioAndMarcaBajaFalse(29)).thenReturn(false);
                when(relevoCustodiaRepository.existsByDirectorSaliente_IdUsuarioAndEstadoRelevoIn(29, estados))
                                .thenReturn(false);
                when(relevoCustodiaRepository.existsByDirectorEntrante_IdUsuarioAndEstadoRelevoIn(29, estados))
                                .thenReturn(true);

                UsuarioUpdateDTO dto = UsuarioUpdateDTO.builder()
                                .carnetIdentidad("4000029")
                                .nombres("Oscar")
                                .apellidos("Nina")
                                .rol(1)
                                .usuarioModificacion(1)
                                .build();

                assertThrows(IllegalStateException.class, () -> usuarioService.actualizarUsuario(29, dto));
                assertThrows(IllegalStateException.class, () -> usuarioService.darBajaLogica(29, 1));
                verify(usuarioRepository, never()).save(any());
        }
}
