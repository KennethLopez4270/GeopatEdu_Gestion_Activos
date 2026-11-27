package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionCierreAnualCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionJuradaDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ValidacionUbmDeclaracionDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DeclaracionJurada;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DeclaracionJuradaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DetalleDeclaracionActivoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeclaracionJuradaModulo14ServiceTest {

    @Mock
    private DeclaracionJuradaRepository declaracionJuradaRepository;
    @Mock
    private DetalleDeclaracionActivoRepository detalleDeclaracionActivoRepository;
    @Mock
    private SieInfraestructuraRepository sieInfraestructuraRepository;
    @Mock
    private UnidadEducativaRepository unidadEducativaRepository;
    @Mock
    private ActivoFijoRepository activoFijoRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private NotificacionService notificacionService;
    @Mock
    private BitacoraAuditoriaService bitacoraAuditoriaService;
    @Mock
    private GeneradorPdfService generadorPdfService;
    @Mock
    private RelevoCustodiaRepository relevoCustodiaRepository;

    @InjectMocks
    private DeclaracionJuradaServiceImpl service;

    private SieInfraestructura infra;
    private UnidadEducativa ue;
    private Usuario directorTitular;
    private Usuario adminUbm;

    @BeforeEach
    void setUp() {
        infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setCodigoSieInfraestructura("80730001");
        infra.setNombreEdificio("Edificio Central");

        ue = new UnidadEducativa();
        ue.setIdUe(10);
        ue.setNombreColegio("U.E. Copacabana");
        ue.setCodigoSieAcademico("80731010");
        ue.setTurno(4);
        ue.setSieInfraestructura(infra);
        ue.setUsuarioDirectorTitularActual(4);
        infra.setUeResponsable(ue);

        directorTitular = new Usuario();
        directorTitular.setIdUsuario(4);
        directorTitular.setRol(4);
        directorTitular.setNombres("Elena");
        directorTitular.setApellidos("Paredes");
        directorTitular.setMarcaBaja(false);
        directorTitular.setUnidadEducativa(ue);

        adminUbm = new Usuario();
        adminUbm.setIdUsuario(1);
        adminUbm.setRol(1);
        adminUbm.setNombres("Admin");
        adminUbm.setApellidos("UBM");
        adminUbm.setMarcaBaja(false);
    }

    @Test
    void testListarTodasDeclaracionesPorUe_NoFiltraDatosDeOtrasUesCuandoEstaVacia() {
        when(declaracionJuradaRepository.findByUnidadEducativa_IdUeOrderByFechaFirmaDigitalDesc(99))
                .thenReturn(List.of());

        List<DeclaracionJuradaDTO> resultado = service.listarTodasDeclaraciones(99);

        assertTrue(resultado.isEmpty());
        verify(declaracionJuradaRepository, never()).findAllByOrderByFechaFirmaDigitalDesc();
    }

    @Test
    void testGenerarCierreGestionAnual_BloqueaRelevoAbiertoUeAcefalaInactivoYCeroActivos() {
        DeclaracionCierreAnualCreateDTO dto = DeclaracionCierreAnualCreateDTO.builder()
                .idUe(10)
                .usuarioDirector(4)
                .gestion(2026)
                .tipoAlcance(1)
                .build();

        // 1. Director inactivo
        Usuario inactivo = new Usuario();
        inactivo.setIdUsuario(4);
        inactivo.setRol(4);
        inactivo.setMarcaBaja(true);
        when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ue));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(inactivo));
        assertThrows(SecurityException.class, () -> service.generarCierreGestionAnual(dto));

        // 2. U.E. acéfala (usuarioDirectorTitularActual == null)
        ue.setUsuarioDirectorTitularActual(null);
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorTitular));
        assertThrows(SecurityException.class, () -> service.generarCierreGestionAnual(dto));

        // 3. Relevo de custodia abierto en PENDIENTE_FIRMA / EN_VALIDACION_UBM
        ue.setUsuarioDirectorTitularActual(4);
        when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(10), any()))
                .thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.generarCierreGestionAnual(dto));

        // 4. 0 activos en el alcance seleccionado
        when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(10), any()))
                .thenReturn(false);
        when(declaracionJuradaRepository.findByUnidadEducativa_IdUeAndGestion(10, 2026)).thenReturn(List.of());
        when(activoFijoRepository.findActivosExclusivosPorUe(10)).thenReturn(List.of());
        assertThrows(IllegalStateException.class, () -> service.generarCierreGestionAnual(dto));
    }

    @Test
    void testSubirPdfSelladoCierre_ValidaMagiaPdfTamanoEstadoYBitacora() {
        DeclaracionJurada dec = new DeclaracionJurada();
        dec.setIdDeclaracion(50);
        dec.setUnidadEducativa(ue);
        dec.setSieInfraestructura(infra);
        dec.setCodigoVerificacionUuid("UUID-DEC-50");
        dec.setEstadoDeclaracion(1);

        byte[] pdfValido = "%PDF-1.4 contenido sellado oficial".getBytes(StandardCharsets.US_ASCII);
        byte[] noPdf = "<html>no soy pdf</html>".getBytes(StandardCharsets.UTF_8);
        byte[] gigante = new byte[15 * 1024 * 1024 + 10];
        gigante[0] = '%'; gigante[1] = 'P'; gigante[2] = 'D'; gigante[3] = 'F'; gigante[4] = '-';

        // Rechaza no-PDF y > 15MB
        assertThrows(IllegalArgumentException.class, () -> service.subirPdfSelladoCierre(50, noPdf, 4));
        assertThrows(IllegalArgumentException.class, () -> service.subirPdfSelladoCierre(50, gigante, 4));

        // Rechaza estados 3 (Enviada) y 4 (Aprobada)
        when(declaracionJuradaRepository.findById(50)).thenReturn(Optional.of(dec));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorTitular));

        dec.setEstadoDeclaracion(3);
        assertThrows(IllegalStateException.class, () -> service.subirPdfSelladoCierre(50, pdfValido, 4));

        dec.setEstadoDeclaracion(4);
        assertThrows(IllegalStateException.class, () -> service.subirPdfSelladoCierre(50, pdfValido, 4));

        // Acepta estado 5 (Observada) -> pasa a 3 y registra CARGA_PDF_CIERRE_GESTION
        dec.setEstadoDeclaracion(5);
        when(declaracionJuradaRepository.save(any(DeclaracionJurada.class))).thenAnswer(inv -> inv.getArgument(0));
        when(detalleDeclaracionActivoRepository.findByDeclaracionJurada_IdDeclaracion(50)).thenReturn(List.of());

        DeclaracionJuradaDTO res = service.subirPdfSelladoCierre(50, pdfValido, 4);

        assertEquals(3, res.getEstadoDeclaracion());
        ArgumentCaptor<BitacoraCreateDTO> captor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
        verify(bitacoraAuditoriaService).registrarEvento(captor.capture());
        assertEquals("CARGA_PDF_CIERRE_GESTION", captor.getValue().getAccionRealizada());
        assertEquals("declaraciones_juradas", captor.getValue().getTablaAfectada());
        assertEquals(50, captor.getValue().getIdRegistroAfectado());
    }

    @Test
    void testValidarCierreUbm_ValidaRolEstadoPdfDictamenYBitacora() {
        DeclaracionJurada dec = new DeclaracionJurada();
        dec.setIdDeclaracion(60);
        dec.setUnidadEducativa(ue);
        dec.setSieInfraestructura(infra);
        dec.setUsuarioDirector(4);
        dec.setGestion(2026);
        dec.setCodigoVerificacionUuid("UUID-DEC-60");
        dec.setEstadoDeclaracion(3);
        dec.setDocumentoSellado("%PDF-1.4 sellado".getBytes(StandardCharsets.US_ASCII));

        when(declaracionJuradaRepository.findById(60)).thenReturn(Optional.of(dec));

        // 1. Usuario null o no-Rol 1 rechazado
        assertThrows(SecurityException.class, () -> service.validarCierreUbm(60,
                ValidacionUbmDeclaracionDTO.builder().idUsuarioUbm(null).aprobado(true).build()));

        when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorTitular));
        assertThrows(SecurityException.class, () -> service.validarCierreUbm(60,
                ValidacionUbmDeclaracionDTO.builder().idUsuarioUbm(4).aprobado(true).build()));

        // 2. Estado distinto de 3 rechazado
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
        dec.setEstadoDeclaracion(1);
        assertThrows(IllegalStateException.class, () -> service.validarCierreUbm(60,
                ValidacionUbmDeclaracionDTO.builder().idUsuarioUbm(1).aprobado(true).build()));

        // 3. Sin documentoSellado rechazado
        dec.setEstadoDeclaracion(3);
        dec.setDocumentoSellado(null);
        assertThrows(IllegalStateException.class, () -> service.validarCierreUbm(60,
                ValidacionUbmDeclaracionDTO.builder().idUsuarioUbm(1).aprobado(true).build()));

        // 4. Observar sin dictamenUbm rechazado
        dec.setDocumentoSellado("%PDF-1.4 sellado".getBytes(StandardCharsets.US_ASCII));
        assertThrows(IllegalArgumentException.class, () -> service.validarCierreUbm(60,
                ValidacionUbmDeclaracionDTO.builder().idUsuarioUbm(1).aprobado(false).dictamenUbm("   ").build()));

        // 5. Aprobación exitosa (3 -> 4) registra APROBACION_CIERRE_UBM
        when(declaracionJuradaRepository.save(any(DeclaracionJurada.class))).thenAnswer(inv -> inv.getArgument(0));
        when(detalleDeclaracionActivoRepository.findByDeclaracionJurada_IdDeclaracion(60)).thenReturn(List.of());

        DeclaracionJuradaDTO aprobada = service.validarCierreUbm(60,
                ValidacionUbmDeclaracionDTO.builder()
                        .idUsuarioUbm(1)
                        .aprobado(true)
                        .dictamenUbm("Validado conforme al padrón UBM.")
                        .build());

        assertEquals(4, aprobada.getEstadoDeclaracion());

        // 6. Observación exitosa (3 -> 5) registra OBSERVACION_CIERRE_UBM
        dec.setEstadoDeclaracion(3);
        DeclaracionJuradaDTO observada = service.validarCierreUbm(60,
                ValidacionUbmDeclaracionDTO.builder()
                        .idUsuarioUbm(1)
                        .aprobado(false)
                        .dictamenUbm("Falta sello seco en hoja 2.")
                        .build());

        assertEquals(5, observada.getEstadoDeclaracion());

        ArgumentCaptor<BitacoraCreateDTO> captor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
        verify(bitacoraAuditoriaService, org.mockito.Mockito.times(2)).registrarEvento(captor.capture());
        assertEquals("APROBACION_CIERRE_UBM", captor.getAllValues().get(0).getAccionRealizada());
        assertEquals("OBSERVACION_CIERRE_UBM", captor.getAllValues().get(1).getAccionRealizada());
    }
}
