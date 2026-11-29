package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.inventario.dto.DotacionActaFirmadaArchivoDTO;
import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudDotacion;
import bo.gob.lapaz.geopatedu.inventario.repository.SolicitudDotacionRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.SolicitudIncorporacionRepository;
import bo.gob.lapaz.geopatedu.inventario.service.IncorporacionService;
import bo.gob.lapaz.geopatedu.inventario.service.SolicitudDotacionService;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ArchivoActaPdfDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResumenArchivoActasDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DeclaracionJurada;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DeclaracionJuradaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.TransferenciaCustodiaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Archivo Central de Actas y Respaldos PDF (UBM y DME)")
class ArchivoActasServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private SolicitudDotacionRepository solicitudDotacionRepository;
    @Mock
    private RelevoCustodiaRepository relevoCustodiaRepository;
    @Mock
    private TransferenciaCustodiaRepository transferenciaCustodiaRepository;
    @Mock
    private HistorialMovimientoRepository historialMovimientoRepository;
    @Mock
    private DeclaracionJuradaRepository declaracionJuradaRepository;
    @Mock
    private SolicitudIncorporacionRepository solicitudIncorporacionRepository;

    @Mock
    private SolicitudDotacionService solicitudDotacionService;
    @Mock
    private MovimientoTrazabilidadService movimientoTrazabilidadService;
    @Mock
    private TransferenciaCustodiaService transferenciaCustodiaService;
    @Mock
    private DeclaracionJuradaService declaracionJuradaService;
    @Mock
    private IncorporacionService incorporacionService;

    @InjectMocks
    private ArchivoActasServiceImpl service;

    private Usuario adminUbm;
    private Usuario tecnicoDme;
    private Usuario directorUe;
    private Usuario secretariaUe;

    @BeforeEach
    void setUp() {
        adminUbm = crearUsuario(1, 1, "Carlos", "Mendoza");
        tecnicoDme = crearUsuario(3, 3, "Lucia", "Vargas");
        directorUe = crearUsuario(40, 4, "Elena", "Paredes");
        secretariaUe = crearUsuario(50, 5, "Sofia", "Quispe");
    }

    private Usuario crearUsuario(Integer id, Integer rol, String nombres, String apellidos) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setRol(rol);
        u.setNombres(nombres);
        u.setApellidos(apellidos);
        u.setMarcaBaja(false);
        return u;
    }

    private void mockFuentesMultiModulo() {
        // 1. Dotación (2026-11-25) -> SELLADA_RESPALDADA
        SolicitudDotacionRepository.ActaDotacionResumen dot = mock(SolicitudDotacionRepository.ActaDotacionResumen.class);
        when(dot.getIdSolicitudDotacion()).thenReturn(19);
        when(dot.getNumeroActaAsignacion()).thenReturn("ACTA-DOT-2026-00019");
        when(dot.getFechaRecepcionDirector()).thenReturn(LocalDateTime.of(2026, 11, 25, 10, 0));
        when(dot.getEstadoFlujo()).thenReturn(7);
        when(dot.getIdUe()).thenReturn(10);
        when(dot.getNombreColegio()).thenReturn("U.E. Ayacucho");
        when(dot.getUsuarioDirector()).thenReturn(40);
        when(dot.getCantidad()).thenReturn(30);
        when(dot.getTienePdfFirmado()).thenReturn(true);

        // 2. Transferencia entre U.E. (2026-11-28, más reciente) -> PENDIENTE_FIRMA_REVISION
        TransferenciaCustodiaRepository.ActaTransferenciaResumen trf = mock(TransferenciaCustodiaRepository.ActaTransferenciaResumen.class);
        when(trf.getIdTransferencia()).thenReturn(3);
        when(trf.getCodigoActa()).thenReturn("TRF-2026-0003");
        when(trf.getFechaCreacion()).thenReturn(LocalDateTime.of(2026, 11, 28, 15, 30));
        when(trf.getIdUeOrigen()).thenReturn(10);
        when(trf.getNombreUeOrigen()).thenReturn("U.E. Ayacucho");
        when(trf.getIdUeDestino()).thenReturn(20);
        when(trf.getNombreUeDestino()).thenReturn("U.E. Bolivar");
        when(trf.getDirectorOrigenNombres()).thenReturn("Elena");
        when(trf.getDirectorOrigenApellidos()).thenReturn("Paredes");
        when(trf.getDirectorDestinoNombres()).thenReturn("Luis");
        when(trf.getDirectorDestinoApellidos()).thenReturn("Mamani");
        when(trf.getTotalActivos()).thenReturn(5);
        when(trf.getEstadoActa()).thenReturn("PENDIENTE_REVISION_UBM");
        when(trf.getTienePdfFirmado()).thenReturn(true);

        // 3. Baja Patrimonial (2026-11-20) -> OBSERVADA
        HistorialMovimientoRepository.ActaBajaResumen baja = mock(HistorialMovimientoRepository.ActaBajaResumen.class);
        when(baja.getIdMovimiento()).thenReturn(88);
        when(baja.getNroResolucionRespaldo()).thenReturn("ACTA-BAJ-2026-00004");
        when(baja.getEstadoMovimiento()).thenReturn(5);
        when(baja.getEstaSellado()).thenReturn(false);
        when(baja.getFechaHoraMovimiento()).thenReturn(LocalDateTime.of(2026, 11, 20, 9, 0));
        when(baja.getUsuarioEmisor()).thenReturn(40);
        when(baja.getIdUeActivo()).thenReturn(20);
        when(baja.getNombreUeActivo()).thenReturn("U.E. Bolivar");
        when(baja.getTienePdfFirmado()).thenReturn(false);

        // 4. Declaración Jurada (2026-11-27) -> SELLADA_RESPALDADA
        DeclaracionJuradaRepository.ActaDeclaracionResumen dj = mock(DeclaracionJuradaRepository.ActaDeclaracionResumen.class);
        when(dj.getIdDeclaracion()).thenReturn(12);
        when(dj.getGestion()).thenReturn(2026);
        when(dj.getEstadoDeclaracion()).thenReturn(4);
        when(dj.getFechaSellado()).thenReturn(LocalDateTime.of(2026, 11, 27, 11, 0));
        when(dj.getTotalActivosValidados()).thenReturn(120);
        when(dj.getIdUe()).thenReturn(30);
        when(dj.getNombreColegio()).thenReturn("U.E. Copacabana");
        when(dj.getCodigoSie()).thenReturn("80730030");
        when(dj.getUsuarioDirector()).thenReturn(40);
        when(dj.getTienePdfFirmado()).thenReturn(true);

        when(solicitudDotacionRepository.findResumenesActasDotacion()).thenReturn(List.of(dot));
        when(relevoCustodiaRepository.findResumenesActasRelevo()).thenReturn(List.of());
        when(transferenciaCustodiaRepository.findResumenesActasTransferencia()).thenReturn(List.of(trf));
        when(historialMovimientoRepository.findResumenesActasBaja()).thenReturn(List.of(baja));
        when(declaracionJuradaRepository.findResumenesActasDeclaracion()).thenReturn(List.of(dj));
        when(solicitudIncorporacionRepository.findResumenesActasIncorporacion()).thenReturn(List.of());
        when(usuarioRepository.findAllById(anyIterable())).thenReturn(List.of(directorUe));
    }

    @Test
    @DisplayName("Consolida actas de múltiples módulos ordenadas descendentemente por fecha con KPIs exactos")
    void listarArchivoActas_consolidaOrdenaYCalculaKpis() {
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
        mockFuentesMultiModulo();

        ResumenArchivoActasDTO resumen = service.listarArchivoActas(null, null, null, null, null, 1);

        assertEquals(4, resumen.getTotalActas());
        assertEquals(2, resumen.getTotalSelladasRespaldadas());
        assertEquals(1, resumen.getTotalPendientesFirmaRevision());
        assertEquals(1, resumen.getTotalObservadas());
        assertEquals(1, resumen.getConteoPorTipo().get("DOTACION"));
        assertEquals(1, resumen.getConteoPorTipo().get("TRANSFERENCIA_UE"));
        assertEquals(1, resumen.getConteoPorTipo().get("BAJA_PATRIMONIAL"));
        assertEquals(1, resumen.getConteoPorTipo().get("DECLARACION_JURADA"));

        // Orden descendente por fecha: TRF (Nov 28) -> DJ (Nov 27) -> DOT (Nov 25) -> BAJ (Nov 20)
        assertEquals("TRF-2026-0003", resumen.getActas().get(0).getCodigoActa());
        assertEquals("U.E. Ayacucho → U.E. Bolivar", resumen.getActas().get(0).getNombreUnidadEducativa());
        assertEquals("DECLARACION_JURADA", resumen.getActas().get(1).getTipoActo());
        assertEquals("ACTA-DOT-2026-00019", resumen.getActas().get(2).getCodigoActa());
        assertEquals("ACTA-BAJ-2026-00004", resumen.getActas().get(3).getCodigoActa());
    }

    @Test
    @DisplayName("Filtra por tipoActo, estadoDocumental, idUe (origen o destino en transferencias) y texto q")
    void listarArchivoActas_aplicaFiltrosCombinadosYUeOrigenDestino() {
        when(usuarioRepository.findById(3)).thenReturn(Optional.of(tecnicoDme));
        mockFuentesMultiModulo();

        // Filtro por idUe=20 (U.E. Bolivar es DESTINO en TRF-2026-0003 y titular en ACTA-BAJ-2026-00004)
        ResumenArchivoActasDTO porUeDestino = service.listarArchivoActas(null, null, 20, null, null, 3);
        assertEquals(2, porUeDestino.getTotalActas());
        assertTrue(porUeDestino.getActas().stream().anyMatch(a -> "TRF-2026-0003".equals(a.getCodigoActa())));
        assertTrue(porUeDestino.getActas().stream().anyMatch(a -> "ACTA-BAJ-2026-00004".equals(a.getCodigoActa())));

        // Filtro por tipoActo + estadoDocumental
        ResumenArchivoActasDTO porTipoYEstado = service.listarArchivoActas("DOTACION", "SELLADA_RESPALDADA", null, 2026, null, 3);
        assertEquals(1, porTipoYEstado.getTotalActas());
        assertEquals("ACTA-DOT-2026-00019", porTipoYEstado.getActas().get(0).getCodigoActa());

        // Filtro por búsqueda de código q
        ResumenArchivoActasDTO porCodigo = service.listarArchivoActas(null, null, null, null, "TRF-2026-0003", 3);
        assertEquals(1, porCodigo.getTotalActas());
        assertEquals("TRANSFERENCIA_UE", porCodigo.getActas().get(0).getTipoActo());
    }

    @Test
    @DisplayName("RBAC estricto: Rol 4 (Director) y Rol 5 (Secretaría) reciben SecurityException (403) en listado y PDF")
    void rbac_bloqueaDirectorYSecretariaEnListadoYPdf() {
        when(usuarioRepository.findById(40)).thenReturn(Optional.of(directorUe));
        when(usuarioRepository.findById(50)).thenReturn(Optional.of(secretariaUe));

        assertThrows(SecurityException.class, () -> service.listarArchivoActas(null, null, null, null, null, 40));
        assertThrows(SecurityException.class, () -> service.listarArchivoActas(null, null, null, null, null, 50));
        assertThrows(SecurityException.class, () -> service.obtenerPdfActa("DOTACION", 19, "FIRMADO", 40));
        assertThrows(SecurityException.class, () -> service.obtenerPdfActa("DECLARACION_JURADA", 12, "OFICIAL", 50));
        assertThrows(SecurityException.class, () -> service.listarArchivoActas(null, null, null, null, null, null));
    }

    @Test
    @DisplayName("Endpoint de PDF retorna bytes %PDF- con application/pdf y 404 cuando falta PDF firmado")
    void obtenerPdfActa_retornaPdfValidoY404SiFaltaFirmado() {
        byte[] pdfBytes = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n%%EOF".getBytes(StandardCharsets.UTF_8);

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
        when(usuarioRepository.findById(3)).thenReturn(Optional.of(tecnicoDme));

        // Dotación con PDF firmado válido (Rol 1 UBM)
        SolicitudDotacion dot = new SolicitudDotacion();
        dot.setIdSolicitudDotacion(19);
        dot.setNumeroActaAsignacion("ACTA-DOT-2026-00019");
        when(solicitudDotacionRepository.findById(19)).thenReturn(Optional.of(dot));
        when(solicitudDotacionService.obtenerActaFirmada(19, 1))
                .thenReturn(DotacionActaFirmadaArchivoDTO.builder()
                        .contenido(pdfBytes)
                        .contentType("application/pdf")
                        .nombreArchivo("ACTA-DOT-2026-00019.pdf")
                        .build());

        ArchivoActaPdfDTO resultadoFirmado = service.obtenerPdfActa("DOTACION", 19, "FIRMADO", 1);
        assertNotNull(resultadoFirmado.getBytes());
        assertTrue(new String(resultadoFirmado.getBytes(), StandardCharsets.UTF_8).startsWith("%PDF-"));
        assertEquals("application/pdf", resultadoFirmado.getContentType());
        assertEquals("ACTA-DOT-2026-00019-firmado.pdf", resultadoFirmado.getNombreArchivo());

        // Declaración Jurada PDF oficial (Rol 3 DME)
        DeclaracionJurada decl = new DeclaracionJurada();
        decl.setIdDeclaracion(12);
        decl.setGestion(2026);
        when(declaracionJuradaRepository.findById(12)).thenReturn(Optional.of(decl));
        when(declaracionJuradaService.descargarPdfCartaCierre(12)).thenReturn(pdfBytes);

        ArchivoActaPdfDTO resultadoOficial = service.obtenerPdfActa("DECLARACION_JURADA", 12, "OFICIAL", 3);
        assertEquals("application/pdf", resultadoOficial.getContentType());
        assertTrue(new String(resultadoOficial.getBytes(), StandardCharsets.UTF_8).startsWith("%PDF-"));

        // Baja sin documentoRespaldoSellado -> HTTP 404 NOT_FOUND al pedir FIRMADO
        HistorialMovimiento bajaSinPdf = new HistorialMovimiento();
        bajaSinPdf.setIdMovimiento(88);
        bajaSinPdf.setNroResolucionRespaldo("ACTA-BAJ-2026-00004");
        bajaSinPdf.setDocumentoRespaldoSellado(null);
        when(historialMovimientoRepository.findById(88)).thenReturn(Optional.of(bajaSinPdf));

        ResponseStatusException ex404 = assertThrows(ResponseStatusException.class,
                () -> service.obtenerPdfActa("BAJA_PATRIMONIAL", 88, "FIRMADO", 1));
        assertEquals(HttpStatus.NOT_FOUND, ex404.getStatusCode());
    }
}
