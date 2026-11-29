package bo.gob.lapaz.geopatedu.inventario.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inspeccion.repository.VerificacionPerimetralRepository;
import bo.gob.lapaz.geopatedu.inventario.dto.ImpresionEtiquetasA4RequestDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.ResultadoImpresionEtiquetasA4DTO;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.CatalogoBienRepository;
import bo.gob.lapaz.geopatedu.migracion.repository.ActivoHistoricoRepository;
import bo.gob.lapaz.geopatedu.migracion.repository.CodigoAntiguoActivoRepository;
import bo.gob.lapaz.geopatedu.parametros.repository.ConceptoRepository;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.service.GeneradorPdfService;
import bo.gob.lapaz.geopatedu.trazabilidad.service.GeneradorPdfServiceImpl;
import com.lowagie.text.pdf.PdfReader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ImpresionEtiquetasA4Test {

    @Mock private CatalogoBienRepository catalogoBienRepository;
    @Mock private ActivoFijoRepository activoFijoRepository;
    @Mock private AmbienteRepository ambienteRepository;
    @Mock private SieInfraestructuraRepository sieInfraestructuraRepository;
    @Mock private UnidadEducativaRepository unidadEducativaRepository;
    @Mock private NotificacionService notificacionService;
    @Mock private HistorialMovimientoRepository historialMovimientoRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private BitacoraAuditoriaService bitacoraAuditoriaService;
    @Mock private RelevoCustodiaRepository relevoCustodiaRepository;
    @Mock private ResolutorCustodioService resolutorCustodioService;
    @Mock private ConceptoRepository conceptoRepository;
    @Mock private VerificacionPerimetralRepository verificacionPerimetralRepository;
    @Mock private ActivoHistoricoRepository activoHistoricoRepository;
    @Mock private CodigoAntiguoActivoRepository codigoAntiguoActivoRepository;

    private GeneradorPdfService generadorPdfService;
    private CatalogoActivoServiceImpl catalogoActivoService;

    private SieInfraestructura predio1;
    private SieInfraestructura predio2;
    private UnidadEducativa ue1;
    private UnidadEducativa ue2;
    private Ambiente ambExclusivoUe1;
    private Ambiente ambCompartidoPredio1;
    private Ambiente ambExclusivoUe2;
    private CatalogoBien catalogoPupitre;

    @BeforeEach
    void setUp() {
        generadorPdfService = new GeneradorPdfServiceImpl();
        catalogoActivoService = new CatalogoActivoServiceImpl(
                catalogoBienRepository,
                activoFijoRepository,
                ambienteRepository,
                sieInfraestructuraRepository,
                unidadEducativaRepository,
                notificacionService,
                historialMovimientoRepository,
                usuarioRepository,
                bitacoraAuditoriaService,
                relevoCustodiaRepository,
                resolutorCustodioService,
                conceptoRepository,
                verificacionPerimetralRepository,
                generadorPdfService,
                activoHistoricoRepository,
                codigoAntiguoActivoRepository
        );

        predio1 = new SieInfraestructura();
        predio1.setIdSieInfraestructura(10);
        predio1.setNombreEdificio("Módulo Educativo Copacabana");

        predio2 = new SieInfraestructura();
        predio2.setIdSieInfraestructura(20);
        predio2.setNombreEdificio("Módulo Educativo Miraflores");

        ue1 = new UnidadEducativa();
        ue1.setIdUe(100);
        ue1.setNombreColegio("U.E. Copacabana Primaria");
        ue1.setSieInfraestructura(predio1);
        ue1.setUsuarioDirectorTitularActual(40);

        ue2 = new UnidadEducativa();
        ue2.setIdUe(200);
        ue2.setNombreColegio("U.E. Miraflores Secundaria");
        ue2.setSieInfraestructura(predio2);
        ue2.setUsuarioDirectorTitularActual(41);

        ambExclusivoUe1 = new Ambiente();
        ambExclusivoUe1.setIdAmbiente(1001);
        ambExclusivoUe1.setNombreAmbiente("Aula 1A");
        ambExclusivoUe1.setTipoUso(1);
        ambExclusivoUe1.setUnidadEducativa(ue1);
        ambExclusivoUe1.setSieInfraestructura(predio1);

        ambCompartidoPredio1 = new Ambiente();
        ambCompartidoPredio1.setIdAmbiente(1002);
        ambCompartidoPredio1.setNombreAmbiente("Laboratorio Multiuso");
        ambCompartidoPredio1.setTipoUso(2);
        ambCompartidoPredio1.setUnidadEducativa(null);
        ambCompartidoPredio1.setSieInfraestructura(predio1);

        ambExclusivoUe2 = new Ambiente();
        ambExclusivoUe2.setIdAmbiente(2001);
        ambExclusivoUe2.setNombreAmbiente("Aula 3B");
        ambExclusivoUe2.setTipoUso(1);
        ambExclusivoUe2.setUnidadEducativa(ue2);
        ambExclusivoUe2.setSieInfraestructura(predio2);

        catalogoPupitre = new CatalogoBien();
        catalogoPupitre.setIdCatalogo(1);
        catalogoPupitre.setCodigoClasificador("43110");
        catalogoPupitre.setNombreBien("Pupitre Unipersonal Metálico Escolar");
    }

    private ActivoFijo crearActivo(int id, String codigo, Ambiente ambiente, boolean baja, int estadoLegal) {
        ActivoFijo a = new ActivoFijo();
        a.setIdActivo(id);
        a.setCodigoPatrimonial(codigo);
        a.setAmbiente(ambiente);
        a.setCatalogoBien(catalogoPupitre);
        a.setMarcaBaja(baja);
        a.setEstadoLegal(estadoLegal);
        a.setEstadoFisico(1);
        a.setEsOperativo(true);
        a.setUsuarioCustodio(40);
        return a;
    }

    private Usuario crearUsuario(int id, int rol, UnidadEducativa ue, String nombres, String apellidos) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setRol(rol);
        u.setUnidadEducativa(ue);
        u.setNombres(nombres);
        u.setApellidos(apellidos);
        u.setMarcaBaja(false);
        return u;
    }

    @Test
    void generarPdfA4_formato3x8_loteGrande30ActivosPor2Copias_genera3PaginasSinFallo() throws Exception {
        List<ActivoFijo> activos = new ArrayList<>();
        for (int i = 1; i <= 30; i++) {
            String codigo = String.format("100000000000%03d", i);
            activos.add(crearActivo(i, codigo, ambExclusivoUe1, false, 1));
        }

        byte[] pdf = generadorPdfService.generarPdfEtiquetasMasivasA4(
                activos, "3x8", 2, "uuid-lote-3x8-test", "Lic. Carlos Mamani", "U.E. Copacabana Primaria");

        assertNotNull(pdf);
        assertTrue(pdf.length > 500);
        assertEquals("%PDF-", new String(pdf, 0, 5, StandardCharsets.US_ASCII));

        try (PdfReader reader = new PdfReader(pdf)) {
            // 30 activos × 2 copias = 60 etiquetas -> ceil(60 / 24) = 3 páginas
            assertEquals(3, reader.getNumberOfPages());
        }
    }

    @Test
    void generarPdfA4_formato2x7_ultimaFilaIncompleta_generaPdfValidoConPaginasExactas() throws Exception {
        List<ActivoFijo> activos = new ArrayList<>();
        for (int i = 1; i <= 15; i++) {
            String codigo = String.format("200000000000%03d", i);
            activos.add(crearActivo(i, codigo, ambExclusivoUe1, false, 1));
        }

        byte[] pdf = generadorPdfService.generarPdfEtiquetasMasivasA4(
                activos, "2x7", 1, "uuid-lote-2x7-test", "Admin UBM", "U.E. Copacabana Primaria");

        assertNotNull(pdf);
        assertEquals("%PDF-", new String(pdf, 0, 5, StandardCharsets.US_ASCII));

        try (PdfReader reader = new PdfReader(pdf)) {
            // 15 etiquetas en 2x7 (14 por hoja) -> 2 páginas, última fila incompleta (1 celda)
            assertEquals(2, reader.getNumberOfPages());
        }
    }

    @Test
    void directorRol4_imprimeActivosVigentesDeSuPropiaUe_generaPdfYRegistraBitacora() {
        Usuario director = crearUsuario(40, 4, ue1, "Ana", "Quispe");
        ActivoFijo a1 = crearActivo(101, "100000000000101", ambExclusivoUe1, false, 1);
        ActivoFijo a2 = crearActivo(102, "100000000000102", ambCompartidoPredio1, false, 1);

        when(usuarioRepository.findById(40)).thenReturn(Optional.of(director));
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(40))
                .thenReturn(Optional.of(ue1));
        when(activoFijoRepository.findAllById(List.of(101, 102))).thenReturn(List.of(a1, a2));

        ImpresionEtiquetasA4RequestDTO req = ImpresionEtiquetasA4RequestDTO.builder()
                .idsActivos(List.of(101, 102, 101)) // incluye duplicado para verificar deduplicación
                .formatoGrilla("3x8")
                .copiasPorActivo(2)
                .motivo("Etiquetado inicial")
                .build();

        ResultadoImpresionEtiquetasA4DTO res = catalogoActivoService.generarPdfEtiquetasMasivasA4(req, 40, "192.168.1.50");

        assertNotNull(res);
        assertNotNull(res.getUuidLote());
        assertFalse(res.getUuidLote().isBlank());
        assertEquals(2, res.getCantidadActivosUnicos());
        assertEquals(2, res.getCopiasPorActivo());
        assertEquals(4, res.getTotalEtiquetas());
        assertEquals("3x8", res.getFormatoGrilla());
        assertEquals("%PDF-", new String(res.getPdfBytes(), 0, 5, StandardCharsets.US_ASCII));

        ArgumentCaptor<BitacoraCreateDTO> captor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
        verify(bitacoraAuditoriaService, times(1)).registrarEvento(captor.capture());

        BitacoraCreateDTO logDto = captor.getValue();
        assertEquals("IMPRESION_ETIQUETAS_A4", logDto.getAccionRealizada());
        assertEquals(40, logDto.getIdUsuario());
        assertEquals(res.getUuidLote(), logDto.getCodigoUuidRespaldo());
        assertEquals("192.168.1.50", logDto.getIpOrigen());
        assertTrue(logDto.getDetalleCambio().contains("2 activo(s) único(s)"));
        assertTrue(logDto.getDetalleCambio().contains("4 etiqueta(s)"));
        assertTrue(logDto.getDetalleCambio().contains("Etiquetado inicial"));
        assertTrue(logDto.getDetalleCambio().contains("100000000000101"));
        assertTrue(logDto.getDetalleCambio().contains("100000000000102"));
    }

    @Test
    void directorRol4_intentaIncluirActivoDeOtraUe_lanzaSecurityExceptionYCeroBitacora() {
        Usuario director = crearUsuario(40, 4, ue1, "Ana", "Quispe");
        ActivoFijo propio = crearActivo(101, "100000000000101", ambExclusivoUe1, false, 1);
        ActivoFijo ajeno = crearActivo(201, "200000000000201", ambExclusivoUe2, false, 1);

        when(usuarioRepository.findById(40)).thenReturn(Optional.of(director));
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(40))
                .thenReturn(Optional.of(ue1));
        when(activoFijoRepository.findAllById(List.of(101, 201))).thenReturn(List.of(propio, ajeno));

        ImpresionEtiquetasA4RequestDTO req = ImpresionEtiquetasA4RequestDTO.builder()
                .idsActivos(List.of(101, 201))
                .formatoGrilla("3x8")
                .copiasPorActivo(1)
                .build();

        SecurityException ex = assertThrows(SecurityException.class,
                () -> catalogoActivoService.generarPdfEtiquetasMasivasA4(req, 40, "10.0.0.10"));
        assertTrue(ex.getMessage().contains("otra Unidad Educativa"));
        verifyNoInteractions(bitacoraAuditoriaService);
    }

    @Test
    void directorYAdminUbm_intentanIncluirActivoDadoDeBaja_lanzanIllegalArgumentException() {
        Usuario director = crearUsuario(40, 4, ue1, "Ana", "Quispe");
        Usuario ubm = crearUsuario(1, 1, null, "Admin", "UBM");
        ActivoFijo dadoDeBaja = crearActivo(105, "100000000000105", ambExclusivoUe1, true, 4);

        when(usuarioRepository.findById(40)).thenReturn(Optional.of(director));
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
        when(activoFijoRepository.findAllById(List.of(105))).thenReturn(List.of(dadoDeBaja));

        ImpresionEtiquetasA4RequestDTO req = ImpresionEtiquetasA4RequestDTO.builder()
                .idsActivos(List.of(105))
                .formatoGrilla("3x8")
                .copiasPorActivo(1)
                .build();

        IllegalArgumentException exDir = assertThrows(IllegalArgumentException.class,
                () -> catalogoActivoService.generarPdfEtiquetasMasivasA4(req, 40, "127.0.0.1"));
        assertEquals("No se pueden imprimir etiquetas de activos dados de baja.", exDir.getMessage());

        IllegalArgumentException exUbm = assertThrows(IllegalArgumentException.class,
                () -> catalogoActivoService.generarPdfEtiquetasMasivasA4(req, 1, "127.0.0.1"));
        assertEquals("No se pueden imprimir etiquetas de activos dados de baja.", exUbm.getMessage());

        verifyNoInteractions(bitacoraAuditoriaService);
    }

    @Test
    void rolesNoAutorizados_dmeSecretariaConserje_lanzanSecurityException() {
        Usuario dme = crearUsuario(3, 3, null, "Jefe", "DME");
        Usuario secretaria = crearUsuario(5, 5, ue1, "Maria", "Lopez");
        Usuario conserje = crearUsuario(6, 6, ue1, "Pedro", "Choque");

        when(usuarioRepository.findById(3)).thenReturn(Optional.of(dme));
        when(usuarioRepository.findById(5)).thenReturn(Optional.of(secretaria));
        when(usuarioRepository.findById(6)).thenReturn(Optional.of(conserje));

        ImpresionEtiquetasA4RequestDTO req = ImpresionEtiquetasA4RequestDTO.builder()
                .idsActivos(List.of(101))
                .formatoGrilla("3x8")
                .copiasPorActivo(1)
                .build();

        assertThrows(SecurityException.class, () -> catalogoActivoService.generarPdfEtiquetasMasivasA4(req, 3, "127.0.0.1"));
        assertThrows(SecurityException.class, () -> catalogoActivoService.generarPdfEtiquetasMasivasA4(req, 5, "127.0.0.1"));
        assertThrows(SecurityException.class, () -> catalogoActivoService.generarPdfEtiquetasMasivasA4(req, 6, "127.0.0.1"));
        verifyNoInteractions(bitacoraAuditoriaService);
    }

    @Test
    void ubmRol1_imprimeActivosVigentesDeMultiplesUe_retornaPdfYRegistraBitacora() {
        Usuario ubm = crearUsuario(1, 1, null, "Administrador", "UBM");
        ActivoFijo a1 = crearActivo(101, "100000000000101", ambExclusivoUe1, false, 1);
        ActivoFijo a2 = crearActivo(201, "200000000000201", ambExclusivoUe2, false, 1);

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
        when(activoFijoRepository.findAllById(List.of(101, 201))).thenReturn(List.of(a1, a2));

        ImpresionEtiquetasA4RequestDTO req = ImpresionEtiquetasA4RequestDTO.builder()
                .idsActivos(List.of(101, 201))
                .formatoGrilla("2x7")
                .copiasPorActivo(1)
                .motivo("Reposición de etiquetas deterioradas")
                .build();

        ResultadoImpresionEtiquetasA4DTO res = catalogoActivoService.generarPdfEtiquetasMasivasA4(req, 1, "10.20.30.40");

        assertEquals(2, res.getCantidadActivosUnicos());
        assertEquals(2, res.getTotalEtiquetas());
        assertEquals("2x7", res.getFormatoGrilla());
        assertEquals("%PDF-", new String(res.getPdfBytes(), 0, 5, StandardCharsets.US_ASCII));

        ArgumentCaptor<BitacoraCreateDTO> captor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
        verify(bitacoraAuditoriaService, times(1)).registrarEvento(captor.capture());
        assertEquals("IMPRESION_ETIQUETAS_A4", captor.getValue().getAccionRealizada());
        assertTrue(captor.getValue().getDetalleCambio().contains("Múltiples U.E. (2)"));
    }
}
