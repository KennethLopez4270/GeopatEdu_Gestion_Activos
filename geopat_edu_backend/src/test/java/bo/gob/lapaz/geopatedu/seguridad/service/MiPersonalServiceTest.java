package bo.gob.lapaz.geopatedu.seguridad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.MiPersonalResumenDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.PersonalApoyoDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.PersonalApoyoUpdateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.RegistrarPersonalApoyoDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MiPersonalServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private UnidadEducativaRepository unidadEducativaRepository;

    @Mock
    private BitacoraAuditoriaService bitacoraAuditoriaService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private RelevoCustodiaRepository relevoCustodiaRepository;

    @InjectMocks
    private MiPersonalServiceImpl miPersonalService;

    private Usuario crearUsuario(Integer id, Integer rol, String nombres, String apellidos, String ci, UnidadEducativa ue) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setRol(rol);
        u.setNombres(nombres);
        u.setApellidos(apellidos);
        u.setCarnetIdentidad(ci);
        u.setUnidadEducativa(ue);
        u.setMarcaBaja(false);
        return u;
    }

    private UnidadEducativa crearUe(Integer idUe, String nombre, Integer idDirector) {
        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(idUe);
        ue.setNombreColegio(nombre);
        ue.setCodigoSieAcademico("807300" + idUe);
        ue.setTurno(1);
        ue.setUsuarioDirectorTitularActual(idDirector);
        ue.setMarcaBaja(false);
        return ue;
    }

    @Test
    void testObtenerMiPersonal_DirectorTitular_ListaAsignadosYDisponibles() {
        UnidadEducativa ue = crearUe(10, "U.E. Copacabana Mañana", 40);
        Usuario director = crearUsuario(40, 4, "Víctor", "Morales", "400001 LP", ue);
        Usuario secretariaAsignada = crearUsuario(51, 5, "Ana", "Gómez", "510001 LP", ue);
        Usuario conserjeDisponible = crearUsuario(61, 6, "Luis", "Quispe", "610001 LP", null);

        when(usuarioRepository.findById(40)).thenReturn(Optional.of(director));
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(40))
                .thenReturn(Optional.of(ue));
        when(usuarioRepository.findByRolInAndUnidadEducativa_IdUeAndMarcaBajaFalseOrderByApellidosAsc(List.of(5, 6), 10))
                .thenReturn(List.of(secretariaAsignada));
        when(usuarioRepository.findByRolInAndUnidadEducativaIsNullAndMarcaBajaFalseOrderByApellidosAsc(List.of(5, 6)))
                .thenReturn(List.of(conserjeDisponible));

        MiPersonalResumenDTO resumen = miPersonalService.obtenerMiPersonal(40);

        assertNotNull(resumen);
        assertEquals(10, resumen.getIdUe());
        assertEquals("U.E. Copacabana Mañana", resumen.getNombreColegio());
        assertEquals(1, resumen.getPersonalAsignado().size());
        assertEquals(51, resumen.getPersonalAsignado().get(0).getIdUsuario());
        assertEquals(1, resumen.getPersonalDisponible().size());
        assertEquals(61, resumen.getPersonalDisponible().get(0).getIdUsuario());
        assertNull(resumen.getPersonalDisponible().get(0).getIdUe());
    }

    @Test
    void testVincularPersonal_SecretariaYConserjeLibres_Exitoso() {
        UnidadEducativa ue = crearUe(10, "U.E. Copacabana Mañana", 40);
        Usuario director = crearUsuario(40, 4, "Víctor", "Morales", "400001 LP", ue);
        Usuario secretariaLibre = crearUsuario(52, 5, "Elena", "Mamani", "520001 LP", null);
        Usuario conserjeLibre = crearUsuario(62, 6, "Pedro", "Choque", "620001 LP", null);

        when(usuarioRepository.findById(40)).thenReturn(Optional.of(director));
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(40))
                .thenReturn(Optional.of(ue));
        when(usuarioRepository.findById(52)).thenReturn(Optional.of(secretariaLibre));
        when(usuarioRepository.findById(62)).thenReturn(Optional.of(conserjeLibre));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        PersonalApoyoDTO resSec = miPersonalService.vincularPersonal(40, 52);
        PersonalApoyoDTO resCon = miPersonalService.vincularPersonal(40, 62);

        assertEquals(10, resSec.getIdUe());
        assertEquals(10, secretariaLibre.getUnidadEducativa().getIdUe());
        assertEquals(10, resCon.getIdUe());
        assertEquals(10, conserjeLibre.getUnidadEducativa().getIdUe());
        verify(bitacoraAuditoriaService, org.mockito.Mockito.times(2))
                .registrarEvento(any(BitacoraCreateDTO.class));
    }

    @Test
    void testDesvincularPersonal_DejaIdUeNullYMantieneMarcaBajaFalse() {
        UnidadEducativa ue = crearUe(10, "U.E. Copacabana Mañana", 40);
        Usuario director = crearUsuario(40, 4, "Víctor", "Morales", "400001 LP", ue);
        Usuario secretaria = crearUsuario(51, 5, "Ana", "Gómez", "510001 LP", ue);

        when(usuarioRepository.findById(40)).thenReturn(Optional.of(director));
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(40))
                .thenReturn(Optional.of(ue));
        when(usuarioRepository.findById(51)).thenReturn(Optional.of(secretaria));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        PersonalApoyoDTO res = miPersonalService.desvincularPersonal(40, 51);

        assertNull(res.getIdUe());
        assertNull(secretaria.getUnidadEducativa());
        assertFalse(secretaria.getMarcaBaja());
        verify(bitacoraAuditoriaService).registrarEvento(any(BitacoraCreateDTO.class));
    }

    @Test
    void testVincularPersonal_YaAsignadoAOtraUe_LanzaIllegalArgumentException() {
        UnidadEducativa uePropia = crearUe(10, "U.E. Copacabana", 40);
        UnidadEducativa otraUe = crearUe(20, "U.E. Bolívar", 41);
        Usuario director = crearUsuario(40, 4, "Víctor", "Morales", "400001 LP", uePropia);
        Usuario secretariaOcupada = crearUsuario(55, 5, "María", "Paredes", "550001 LP", otraUe);

        when(usuarioRepository.findById(40)).thenReturn(Optional.of(director));
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(40))
                .thenReturn(Optional.of(uePropia));
        when(usuarioRepository.findById(55)).thenReturn(Optional.of(secretariaOcupada));

        assertThrows(IllegalArgumentException.class, () -> miPersonalService.vincularPersonal(40, 55));
    }

    @Test
    void testVincularPersonal_RolNoApoyo_LanzaIllegalArgumentException() {
        UnidadEducativa uePropia = crearUe(10, "U.E. Copacabana", 40);
        Usuario director = crearUsuario(40, 4, "Víctor", "Morales", "400001 LP", uePropia);

        when(usuarioRepository.findById(40)).thenReturn(Optional.of(director));
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(40))
                .thenReturn(Optional.of(uePropia));

        for (int rolProhibido : List.of(1, 2, 3, 4)) {
            int idObjetivo = 100 + rolProhibido;
            Usuario noApoyo = crearUsuario(idObjetivo, rolProhibido, "Usuario", "Rol" + rolProhibido, "900" + rolProhibido, null);
            when(usuarioRepository.findById(idObjetivo)).thenReturn(Optional.of(noApoyo));

            assertThrows(IllegalArgumentException.class, () -> miPersonalService.vincularPersonal(40, idObjetivo));
        }
    }

    @Test
    void testDesvincularPersonal_DeOtraUe_LanzaSecurityException() {
        UnidadEducativa uePropia = crearUe(10, "U.E. Copacabana", 40);
        UnidadEducativa otraUe = crearUe(20, "U.E. Bolívar", 41);
        Usuario director = crearUsuario(40, 4, "Víctor", "Morales", "400001 LP", uePropia);
        Usuario conserjeAjeno = crearUsuario(65, 6, "Mario", "Rojas", "650001 LP", otraUe);

        when(usuarioRepository.findById(40)).thenReturn(Optional.of(director));
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(40))
                .thenReturn(Optional.of(uePropia));
        when(usuarioRepository.findById(65)).thenReturn(Optional.of(conserjeAjeno));

        assertThrows(SecurityException.class, () -> miPersonalService.desvincularPersonal(40, 65));
    }

    @Test
    void testAccesoDenegado_DirectorSalienteYOtrosRoles_LanzaSecurityException() {
        // Director Saliente: Rol 4 pero sin UE titular activa
        Usuario directorSaliente = crearUsuario(49, 4, "Ex", "Director", "490001 LP", null);
        when(usuarioRepository.findById(49)).thenReturn(Optional.of(directorSaliente));
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(49))
                .thenReturn(Optional.empty());

        assertThrows(SecurityException.class, () -> miPersonalService.obtenerMiPersonal(49));
        assertThrows(SecurityException.class, () -> miPersonalService.vincularPersonal(49, 52));
        assertThrows(SecurityException.class, () -> miPersonalService.desvincularPersonal(49, 51));

        // Otros roles: 1 (UBM), 2 (Inspector), 3 (DME), 5 (Secretaria), 6 (Conserje)
        for (int rol : List.of(1, 2, 3, 5, 6)) {
            int id = 200 + rol;
            Usuario u = crearUsuario(id, rol, "Otro", "Rol" + rol, "800" + rol, null);
            when(usuarioRepository.findById(id)).thenReturn(Optional.of(u));

            assertThrows(SecurityException.class, () -> miPersonalService.obtenerMiPersonal(id));
        }
    }

    @Test
    void testRegistrarPersonal_DirectorTitularCreaSecretariaYConserje_VinculadosASuUeConBCrypt() {
        UnidadEducativa ue = crearUe(10, "U.E. Copacabana Mañana", 40);
        Usuario director = crearUsuario(40, 4, "Víctor", "Morales", "400001 LP", ue);

        when(usuarioRepository.findById(40)).thenReturn(Optional.of(director));
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(40))
                .thenReturn(Optional.of(ue));
        when(usuarioRepository.existsByCarnetIdentidad("7100001")).thenReturn(false);
        when(usuarioRepository.existsByCarnetIdentidad("7100002")).thenReturn(false);
        when(usuarioRepository.existsByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(5, 10)).thenReturn(false);
        when(usuarioRepository.existsByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(6, 10)).thenReturn(false);
        when(passwordEncoder.encode("Clave2026*")).thenReturn("$2a$10$hashBcryptSimulado");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setIdUsuario(u.getRol() == 5 ? 701 : 702);
            return u;
        });

        RegistrarPersonalApoyoDTO dtoSec = RegistrarPersonalApoyoDTO.builder()
                .carnetIdentidad("7100001")
                .nombres("Sonia")
                .apellidos("Quispe")
                .password("Clave2026*")
                .rol(5)
                .build();

        RegistrarPersonalApoyoDTO dtoCon = RegistrarPersonalApoyoDTO.builder()
                .carnetIdentidad("7100002")
                .nombres("Marco")
                .apellidos("Mamani")
                .password("Clave2026*")
                .rol(6)
                .build();

        PersonalApoyoDTO resSec = miPersonalService.registrarPersonal(40, dtoSec);
        PersonalApoyoDTO resCon = miPersonalService.registrarPersonal(40, dtoCon);

        assertEquals(701, resSec.getIdUsuario());
        assertEquals(10, resSec.getIdUe());
        assertEquals(5, resSec.getRol());
        assertEquals(702, resCon.getIdUsuario());
        assertEquals(10, resCon.getIdUe());
        assertEquals(6, resCon.getRol());

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository, org.mockito.Mockito.times(2)).save(captor.capture());
        for (Usuario guardado : captor.getAllValues()) {
            assertEquals("$2a$10$hashBcryptSimulado", guardado.getContrasenaHash());
            assertEquals(10, guardado.getUnidadEducativa().getIdUe());
            assertFalse(guardado.getMarcaBaja());
        }
        verify(bitacoraAuditoriaService, org.mockito.Mockito.times(2))
                .registrarEvento(any(BitacoraCreateDTO.class));
    }

    @Test
    void testRegistrarPersonal_RolNoPermitidoOCiDuplicadoOCupoLleno_LanzaIllegalArgumentException() {
        UnidadEducativa ue = crearUe(10, "U.E. Copacabana Mañana", 40);
        Usuario director = crearUsuario(40, 4, "Víctor", "Morales", "400001 LP", ue);

        when(usuarioRepository.findById(40)).thenReturn(Optional.of(director));
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(40))
                .thenReturn(Optional.of(ue));

        // 1) Roles prohibidos (1, 2, 3, 4)
        for (int rolProhibido : List.of(1, 2, 3, 4)) {
            RegistrarPersonalApoyoDTO dto = RegistrarPersonalApoyoDTO.builder()
                    .carnetIdentidad("790000" + rolProhibido)
                    .nombres("Test")
                    .apellidos("Rol")
                    .password("Password123!")
                    .rol(rolProhibido)
                    .build();
            assertThrows(IllegalArgumentException.class, () -> miPersonalService.registrarPersonal(40, dto));
        }

        // 2) CI duplicado
        when(usuarioRepository.existsByCarnetIdentidad("7000001")).thenReturn(true);
        RegistrarPersonalApoyoDTO dtoDup = RegistrarPersonalApoyoDTO.builder()
                .carnetIdentidad("7000001")
                .nombres("Ana")
                .apellidos("Duplicada")
                .password("Password123!")
                .rol(5)
                .build();
        assertThrows(IllegalArgumentException.class, () -> miPersonalService.registrarPersonal(40, dtoDup));

        // 3) Cupo máximo por puesto ocupado (máx. 1 por cargo en la U.E.)
        when(usuarioRepository.existsByCarnetIdentidad("7000099")).thenReturn(false);
        when(usuarioRepository.existsByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(5, 10)).thenReturn(true);
        RegistrarPersonalApoyoDTO dtoCupo = RegistrarPersonalApoyoDTO.builder()
                .carnetIdentidad("7000099")
                .nombres("Segunda")
                .apellidos("Secretaria")
                .password("Password123!")
                .rol(5)
                .build();
        assertThrows(IllegalArgumentException.class, () -> miPersonalService.registrarPersonal(40, dtoCupo));
    }

    @Test
    void testRegistrarPersonal_DirectorSalienteYOtrosRoles_LanzaSecurityException() {
        RegistrarPersonalApoyoDTO dto = RegistrarPersonalApoyoDTO.builder()
                .carnetIdentidad("7800001")
                .nombres("Sonia")
                .apellidos("Quispe")
                .password("Password123!")
                .rol(5)
                .build();

        // Director Saliente (Rol 4 sin UE titular activa)
        Usuario saliente = crearUsuario(49, 4, "Ex", "Director", "490001 LP", null);
        when(usuarioRepository.findById(49)).thenReturn(Optional.of(saliente));
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(49))
                .thenReturn(Optional.empty());
        assertThrows(SecurityException.class, () -> miPersonalService.registrarPersonal(49, dto));

        // Otros roles: 1, 2, 3, 5, 6
        for (int rol : List.of(1, 2, 3, 5, 6)) {
            int id = 300 + rol;
            Usuario u = crearUsuario(id, rol, "Usuario", "Rol" + rol, "300" + rol, null);
            when(usuarioRepository.findById(id)).thenReturn(Optional.of(u));
            assertThrows(SecurityException.class, () -> miPersonalService.registrarPersonal(id, dto));
        }
    }

    @Test
    void testActualizarPersonal_DirectorTitularEditaDatosYCambiaCargoSinPassword_PreservaUe() {
        UnidadEducativa ue = crearUe(10, "U.E. Copacabana Mañana", 40);
        Usuario director = crearUsuario(40, 4, "Víctor", "Morales", "400001 LP", ue);
        Usuario secretaria = crearUsuario(51, 5, "Ana", "Gómez", "510001 LP", ue);
        secretaria.setContrasenaHash("$2a$10$hashOriginal");

        PersonalApoyoUpdateDTO dto = PersonalApoyoUpdateDTO.builder()
                .carnetIdentidad(" 510001 LP ")
                .nombres(" Ana María ")
                .apellidos(" Gómez Quispe ")
                .password(null)
                .rol(6) // Cambio de cargo 5 -> 6 con cupo libre
                .idUe(999) // Debe ser ignorado: director no puede cambiar UE
                .build();

        when(usuarioRepository.findById(40)).thenReturn(Optional.of(director));
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(40))
                .thenReturn(Optional.of(ue));
        when(usuarioRepository.findById(51)).thenReturn(Optional.of(secretaria));
        when(usuarioRepository.existsByCarnetIdentidadAndIdUsuarioNot("510001 LP", 51)).thenReturn(false);
        when(usuarioRepository.findFirstByRolAndUnidadEducativa_IdUeAndMarcaBajaFalseAndIdUsuarioNot(6, 10, 51))
                .thenReturn(Optional.empty());
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        PersonalApoyoDTO res = miPersonalService.actualizarPersonal(40, 51, dto);

        assertEquals("Ana María", res.getNombres());
        assertEquals(6, res.getRol());
        assertEquals(10, res.getIdUe()); // Preserva UE titular
        assertEquals("$2a$10$hashOriginal", secretaria.getContrasenaHash());
        verify(bitacoraAuditoriaService).registrarEvento(any(BitacoraCreateDTO.class));
    }

    @Test
    void testActualizarPersonal_BloqueaCupoOcupadoConNombreYCi() {
        UnidadEducativa ue = crearUe(10, "U.E. Copacabana Mañana", 40);
        Usuario director = crearUsuario(40, 4, "Víctor", "Morales", "400001 LP", ue);
        Usuario secretaria = crearUsuario(51, 5, "Ana", "Gómez", "510001 LP", ue);
        Usuario conserjeActual = crearUsuario(61, 6, "Pedro", "Choque", "610099 LP", ue);

        PersonalApoyoUpdateDTO dto = PersonalApoyoUpdateDTO.builder()
                .carnetIdentidad("510001 LP")
                .nombres("Ana")
                .apellidos("Gómez")
                .rol(6)
                .build();

        when(usuarioRepository.findById(40)).thenReturn(Optional.of(director));
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(40))
                .thenReturn(Optional.of(ue));
        when(usuarioRepository.findById(51)).thenReturn(Optional.of(secretaria));
        when(usuarioRepository.existsByCarnetIdentidadAndIdUsuarioNot("510001 LP", 51)).thenReturn(false);
        when(usuarioRepository.findFirstByRolAndUnidadEducativa_IdUeAndMarcaBajaFalseAndIdUsuarioNot(6, 10, 51))
                .thenReturn(Optional.of(conserjeActual));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> miPersonalService.actualizarPersonal(40, 51, dto));
        org.junit.jupiter.api.Assertions.assertTrue(ex.getMessage().contains("Pedro Choque"));
        org.junit.jupiter.api.Assertions.assertTrue(ex.getMessage().contains("610099 LP"));
    }

    @Test
    void testActualizarPersonal_BloqueaOtraUeYRolProhibidoYDirectorSalienteConRelevo() {
        UnidadEducativa uePropia = crearUe(10, "U.E. Copacabana", 40);
        UnidadEducativa otraUe = crearUe(20, "U.E. Bolívar", 41);
        Usuario director = crearUsuario(40, 4, "Víctor", "Morales", "400001 LP", uePropia);
        Usuario ajeno = crearUsuario(55, 5, "Otro", "Colegio", "550001", otraUe);
        Usuario propio = crearUsuario(51, 5, "Ana", "Gómez", "510001", uePropia);

        when(usuarioRepository.findById(40)).thenReturn(Optional.of(director));
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(40))
                .thenReturn(Optional.of(uePropia));
        when(usuarioRepository.findById(55)).thenReturn(Optional.of(ajeno));
        when(usuarioRepository.findById(51)).thenReturn(Optional.of(propio));

        PersonalApoyoUpdateDTO dtoValido = PersonalApoyoUpdateDTO.builder()
                .carnetIdentidad("550001").nombres("Otro").apellidos("Colegio").rol(5).build();
        assertThrows(SecurityException.class, () -> miPersonalService.actualizarPersonal(40, 55, dtoValido));

        PersonalApoyoUpdateDTO dtoRol4 = PersonalApoyoUpdateDTO.builder()
                .carnetIdentidad("510001").nombres("Ana").apellidos("Gómez").rol(4).build();
        assertThrows(IllegalArgumentException.class, () -> miPersonalService.actualizarPersonal(40, 51, dtoRol4));

        // Director saliente con relevo abierto -> SecurityException
        when(relevoCustodiaRepository.existsByDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                40, List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM", "OBSERVADO_RECHAZADO"))).thenReturn(true);
        assertThrows(SecurityException.class, () -> miPersonalService.actualizarPersonal(40, 51, dtoValido));
    }
}
