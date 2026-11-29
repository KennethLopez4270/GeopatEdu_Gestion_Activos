package bo.gob.lapaz.geopatedu.common.security;

import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.CambioContrasenaDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import bo.gob.lapaz.geopatedu.seguridad.service.UsuarioServiceImpl;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PoliticaContrasenaTest {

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

    @Test
    void testAceptaContrasenasFuertesYDefault() {
        assertEquals("Password123!", PoliticaContrasena.CONTRASENA_POR_DEFECTO);
        assertDoesNotThrow(() -> PoliticaContrasena.validar("Password123!"));
        assertDoesNotThrow(() -> PoliticaContrasena.validar("Geopat#2026"));
        assertDoesNotThrow(() -> PoliticaContrasena.validar("Segura@99"));
    }

    @Test
    void testRechazaContrasenasDebilesOConEspacios() {
        IllegalArgumentException exCorta = assertThrows(
                IllegalArgumentException.class, () -> PoliticaContrasena.validar("Pass1!"));
        assertTrue(exCorta.getMessage().contains("8 caracteres"));

        IllegalArgumentException exSinNumero = assertThrows(
                IllegalArgumentException.class, () -> PoliticaContrasena.validar("Password!"));
        assertTrue(exSinNumero.getMessage().contains("número"));

        IllegalArgumentException exSinSigno = assertThrows(
                IllegalArgumentException.class, () -> PoliticaContrasena.validar("Password123"));
        assertTrue(exSinSigno.getMessage().contains("signo"));

        IllegalArgumentException exSinMayus = assertThrows(
                IllegalArgumentException.class, () -> PoliticaContrasena.validar("password123!"));
        assertTrue(exSinMayus.getMessage().contains("mayúscula"));

        IllegalArgumentException exSinMinus = assertThrows(
                IllegalArgumentException.class, () -> PoliticaContrasena.validar("PASSWORD123!"));
        assertTrue(exSinMinus.getMessage().contains("minúscula"));

        IllegalArgumentException exConEspacios = assertThrows(
                IllegalArgumentException.class, () -> PoliticaContrasena.validar("Pass word1!"));
        assertTrue(exConEspacios.getMessage().contains("espacios"));

        assertThrows(IllegalArgumentException.class, () -> PoliticaContrasena.validar(null));
        assertThrows(IllegalArgumentException.class, () -> PoliticaContrasena.validar(""));
    }

    @Test
    void testCrearUsuarioSinContrasena_AsignaDefaultPassword123Encriptada() {
        Usuario admin = new Usuario();
        admin.setIdUsuario(1);
        admin.setRol(1);

        UsuarioCreateDTO dto = UsuarioCreateDTO.builder()
                .carnetIdentidad("9001122")
                .nombres("Lucía")
                .apellidos("Paredes")
                .password("")
                .rol(1)
                .usuarioCreacion(1)
                .build();

        when(usuarioRepository.existsByCarnetIdentidad("9001122")).thenReturn(false);
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));
        when(passwordEncoder.encode("Password123!")).thenReturn("$2a$10$defaultHash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setIdUsuario(55);
            return u;
        });

        usuarioService.registrarUsuario(dto);

        verify(passwordEncoder, times(1)).encode("Password123!");
        verify(usuarioRepository, times(1)).save(argThat(u -> "$2a$10$defaultHash".equals(u.getContrasenaHash())));
    }

    @Test
    void testCrearYCambiarContrasenaDebil_LanzaIllegalArgumentException() {
        UsuarioCreateDTO dtoDebil = UsuarioCreateDTO.builder()
                .carnetIdentidad("9001133")
                .nombres("Pedro")
                .apellidos("Vargas")
                .password("12345678")
                .rol(1)
                .build();

        assertThrows(IllegalArgumentException.class, () -> usuarioService.registrarUsuario(dtoDebil));
        verify(usuarioRepository, never()).save(any());

        Usuario usuario = new Usuario();
        usuario.setIdUsuario(10);
        usuario.setRol(4);
        usuario.setMarcaBaja(false);
        usuario.setContrasenaHash("$2a$10$actualHash");

        when(usuarioRepository.findById(10)).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("Password123!", "$2a$10$actualHash")).thenReturn(true);

        CambioContrasenaDTO cambioDebil = new CambioContrasenaDTO();
        cambioDebil.setPasswordActual("Password123!");
        cambioDebil.setPasswordNueva("Password123"); // sin signo
        cambioDebil.setConfirmacionPassword("Password123");

        assertThrows(IllegalArgumentException.class, () -> usuarioService.cambiarMiContrasena(10, cambioDebil));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void testRestablecerContrasenaPorUbm_AsignaPassword123YRegistraBitacora() {
        Usuario admin = new Usuario();
        admin.setIdUsuario(1);
        admin.setRol(1);
        admin.setMarcaBaja(false);

        Usuario objetivo = new Usuario();
        objetivo.setIdUsuario(25);
        objetivo.setCarnetIdentidad("4000025");
        objetivo.setNombres("Mario");
        objetivo.setApellidos("Torrez");
        objetivo.setRol(4);
        objetivo.setMarcaBaja(false);
        objetivo.setContrasenaHash("$2a$10$viejo");

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));
        when(usuarioRepository.findById(25)).thenReturn(Optional.of(objetivo));
        when(passwordEncoder.encode("Password123!")).thenReturn("$2a$10$resetHash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        usuarioService.restablecerContrasena(25, 1);

        assertEquals("$2a$10$resetHash", objetivo.getContrasenaHash());
        verify(passwordEncoder, times(1)).encode("Password123!");

        ArgumentCaptor<BitacoraCreateDTO> cap = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
        verify(bitacoraAuditoriaService, times(1)).registrarEvento(cap.capture());
        assertEquals("RESTABLECIMIENTO_CONTRASENA", cap.getValue().getAccionRealizada());

        // No-UBM bloqueado con SecurityException
        Usuario director = new Usuario();
        director.setIdUsuario(4);
        director.setRol(4);
        director.setMarcaBaja(false);
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
        assertThrows(SecurityException.class, () -> usuarioService.restablecerContrasena(25, 4));
    }
}
