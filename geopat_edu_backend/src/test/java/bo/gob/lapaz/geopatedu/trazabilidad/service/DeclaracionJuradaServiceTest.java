package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.CierreSelladoDeclaracionDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionJuradaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionJuradaDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DeclaracionJurada;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DetalleDeclaracionActivo;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DeclaracionJuradaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DetalleDeclaracionActivoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeclaracionJuradaServiceTest {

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

    @InjectMocks
    private DeclaracionJuradaServiceImpl declaracionJuradaService;

    @Test
    void testEmitirDeclaracionJurada() {
        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setCodigoSieInfraestructura("SIE-001");

        ActivoFijo a1 = new ActivoFijo();
        a1.setIdActivo(10);
        a1.setUsuarioCustodio(5);
        a1.setEstadoFisico(701);
        a1.setEsOperativo(true);

        DeclaracionJuradaCreateDTO dto = DeclaracionJuradaCreateDTO.builder()
                .idSieInfraestructura(1)
                .usuarioDirector(5)
                .tipoActa(1001)
                .documentoPdf("PDF original bytes".getBytes())
                .build();

        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
        when(activoFijoRepository.findByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalse(1))
                .thenReturn(List.of(a1));
        when(declaracionJuradaRepository.save(any(DeclaracionJurada.class))).thenAnswer(i -> {
            DeclaracionJurada d = i.getArgument(0);
            d.setIdDeclaracion(1);
            return d;
        });
        when(detalleDeclaracionActivoRepository.save(any(DetalleDeclaracionActivo.class))).thenAnswer(i -> i.getArgument(0));

        DeclaracionJuradaDTO res = declaracionJuradaService.emitirDeclaracionJurada(dto);

        assertNotNull(res);
        assertEquals(1, res.getIdDeclaracion());
        assertEquals(1, res.getTotalActivosValidados());
        assertNotNull(res.getCodigoVerificacionUuid());
        assertTrue(res.getTieneDocumentoPdf());
        assertEquals(false, res.getEstaSellado());
        verify(bitacoraAuditoriaService).registrarEvento(any(BitacoraCreateDTO.class));
    }

    @Test
    void testEmitirDeclaracionJurada_GenerarPdfAutomatico() {
        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setCodigoSieInfraestructura("SIE-001");

        ActivoFijo a1 = new ActivoFijo();
        a1.setIdActivo(10);
        a1.setUsuarioCustodio(5);
        a1.setEstadoFisico(701);
        a1.setEsOperativo(true);

        DeclaracionJuradaCreateDTO dto = DeclaracionJuradaCreateDTO.builder()
                .idSieInfraestructura(1)
                .usuarioDirector(5)
                .tipoActa(1001)
                .documentoPdf(null) // Sin PDF manual para que invoque al generador OpenPDF
                .build();

        byte[] pdfGenerado = "%PDF-1.4 generado por OpenPDF".getBytes();

        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
        when(activoFijoRepository.findByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalse(1))
                .thenReturn(List.of(a1));
        when(generadorPdfService.generarPdfDeclaracionJurada(any(), any())).thenReturn(pdfGenerado);
        when(declaracionJuradaRepository.save(any(DeclaracionJurada.class))).thenAnswer(i -> {
            DeclaracionJurada d = i.getArgument(0);
            d.setIdDeclaracion(2);
            return d;
        });
        when(detalleDeclaracionActivoRepository.save(any(DetalleDeclaracionActivo.class))).thenAnswer(i -> i.getArgument(0));

        DeclaracionJuradaDTO res = declaracionJuradaService.emitirDeclaracionJurada(dto);

        assertNotNull(res);
        assertEquals(2, res.getIdDeclaracion());
        assertTrue(res.getTieneDocumentoPdf());
        verify(generadorPdfService).generarPdfDeclaracionJurada(any(), any());
    }

    @Test
    void testRegistrarDocumentoSellado_Success() {
        DeclaracionJurada d = new DeclaracionJurada();
        d.setIdDeclaracion(1);
        d.setCodigoVerificacionUuid("uuid-12345");
        d.setEstaSellado(false);

        CierreSelladoDeclaracionDTO dto = CierreSelladoDeclaracionDTO.builder()
                .usuarioEjecutor(5)
                .documentoSellado("PDF sellado bytes".getBytes())
                .build();

        when(declaracionJuradaRepository.findById(1)).thenReturn(Optional.of(d));
        when(declaracionJuradaRepository.save(any(DeclaracionJurada.class))).thenAnswer(i -> i.getArgument(0));
        when(detalleDeclaracionActivoRepository.findByDeclaracionJurada_IdDeclaracion(1)).thenReturn(List.of());

        DeclaracionJuradaDTO res = declaracionJuradaService.registrarDocumentoSellado(1, dto);

        assertNotNull(res);
        assertTrue(res.getEstaSellado());
        assertTrue(res.getTieneDocumentoSellado());
        verify(bitacoraAuditoriaService).registrarEvento(any(BitacoraCreateDTO.class));
    }

    @Test
    void testRegistrarDocumentoSellado_NullDocument_ThrowsException() {
        CierreSelladoDeclaracionDTO dto = CierreSelladoDeclaracionDTO.builder()
                .usuarioEjecutor(5)
                .documentoSellado(null)
                .build();

        assertThrows(IllegalArgumentException.class, () -> declaracionJuradaService.registrarDocumentoSellado(1, dto));
    }

    @Test
    void testVerificarPorUuid_Success() {
        DeclaracionJurada d = new DeclaracionJurada();
        d.setIdDeclaracion(1);
        d.setCodigoVerificacionUuid("uuid-12345");
        d.setTotalActivosValidados(1);
        d.setFechaFirmaDigital(LocalDateTime.now());

        DetalleDeclaracionActivo det = new DetalleDeclaracionActivo();
        det.setIdDetalleDeclaracion(1);
        det.setEstadoFisicoAlFirmar(701);
        det.setEsOperativoAlFirmar(true);

        when(declaracionJuradaRepository.findByCodigoVerificacionUuid("uuid-12345")).thenReturn(Optional.of(d));
        when(detalleDeclaracionActivoRepository.findByDeclaracionJurada_IdDeclaracion(1)).thenReturn(List.of(det));

        DeclaracionJuradaDTO res = declaracionJuradaService.verificarPorUuid("uuid-12345");

        assertNotNull(res);
        assertEquals("uuid-12345", res.getCodigoVerificacionUuid());
        assertEquals(1, res.getDetalles().size());
        assertTrue(res.getDetalles().get(0).getEsOperativoAlFirmar());
    }

    @Test
    void testVerificarPorUuid_NotFound_ThrowsException() {
        when(declaracionJuradaRepository.findByCodigoVerificacionUuid("uuid-no-existe")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> declaracionJuradaService.verificarPorUuid("uuid-no-existe"));
    }

    @Test
    void testListarPorInfraestructura() {
        DeclaracionJurada d = new DeclaracionJurada();
        d.setIdDeclaracion(1);

        when(declaracionJuradaRepository.findBySieInfraestructura_IdSieInfraestructuraOrderByFechaFirmaDigitalDesc(1))
                .thenReturn(List.of(d));
        when(detalleDeclaracionActivoRepository.findByDeclaracionJurada_IdDeclaracion(1))
                .thenReturn(List.of());

        List<DeclaracionJuradaDTO> list = declaracionJuradaService.listarPorInfraestructura(1);

        assertEquals(1, list.size());
    }

    @Test
    void testListarSelladasPorInfraestructura() {
        DeclaracionJurada d = new DeclaracionJurada();
        d.setIdDeclaracion(1);
        d.setEstaSellado(true);

        when(declaracionJuradaRepository.findBySieInfraestructura_IdSieInfraestructuraAndEstaSelladoTrueOrderByFechaSelladoDesc(1))
                .thenReturn(List.of(d));
        when(detalleDeclaracionActivoRepository.findByDeclaracionJurada_IdDeclaracion(1))
                .thenReturn(List.of());

        List<DeclaracionJuradaDTO> list = declaracionJuradaService.listarSelladasPorInfraestructura(1);

        assertEquals(1, list.size());
    }

    @Test
    void testObtenerPdfOriginal_Success() {
        byte[] pdfBytes = "pdf test bytes".getBytes();
        DeclaracionJurada d = new DeclaracionJurada();
        d.setIdDeclaracion(1);
        d.setDocumentoPdf(pdfBytes);

        when(declaracionJuradaRepository.findById(1)).thenReturn(Optional.of(d));

        byte[] result = declaracionJuradaService.obtenerPdfOriginal(1);
        assertArrayEquals(pdfBytes, result);
    }

    @Test
    void testObtenerPdfSellado_Success() {
        byte[] pdfBytes = "pdf sellado test bytes".getBytes();
        DeclaracionJurada d = new DeclaracionJurada();
        d.setIdDeclaracion(1);
        d.setEstaSellado(true);
        d.setDocumentoSellado(pdfBytes);

        when(declaracionJuradaRepository.findById(1)).thenReturn(Optional.of(d));

        byte[] result = declaracionJuradaService.obtenerPdfSellado(1);
        assertArrayEquals(pdfBytes, result);
    }

    @Test
    void testObtenerPdfSellado_NotSealed_ThrowsException() {
        DeclaracionJurada d = new DeclaracionJurada();
        d.setIdDeclaracion(1);
        d.setEstaSellado(false);

        when(declaracionJuradaRepository.findById(1)).thenReturn(Optional.of(d));

        assertThrows(IllegalArgumentException.class, () -> declaracionJuradaService.obtenerPdfSellado(1));
    }
}
