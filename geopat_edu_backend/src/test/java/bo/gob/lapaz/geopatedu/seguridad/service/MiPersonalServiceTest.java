package bo.gob.lapaz.geopatedu.seguridad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.MiPersonalResumenDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.PersonalApoyoDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
}
