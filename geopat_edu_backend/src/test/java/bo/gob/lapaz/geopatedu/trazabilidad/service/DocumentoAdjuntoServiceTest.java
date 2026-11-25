package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudIncorporacion;
import bo.gob.lapaz.geopatedu.inventario.repository.SolicitudIncorporacionRepository;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DocumentoAdjuntoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DocumentoAdjuntoTramite;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DocumentoAdjuntoTramiteRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentoAdjuntoServiceTest {

    @Mock
    private DocumentoAdjuntoTramiteRepository adjuntoRepository;
    @Mock
    private HistorialMovimientoRepository historialMovimientoRepository;
    @Mock
    private SolicitudIncorporacionRepository solicitudIncorporacionRepository;
    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private DocumentoAdjuntoServiceImpl service;

    private UnidadEducativa ue1;
    private UnidadEducativa ue2;
    private Usuario adminUbm;
    private Usuario directorUe1;
    private Usuario directorUe2;
    private HistorialMovimiento bajaAbierta;
    private SolicitudIncorporacion incorpAbierta;

    @BeforeEach
    void setUp() {
        ue1 = new UnidadEducativa();
        ue1.setIdUe(10);
        ue1.setNombreColegio("U.E. Copacabana");

        ue2 = new UnidadEducativa();
        ue2.setIdUe(20);
        ue2.setNombreColegio("U.E. Bolívar");

        adminUbm = new Usuario();
        adminUbm.setIdUsuario(1);
        adminUbm.setNombres("Admin");
        adminUbm.setApellidos("UBM");
        adminUbm.setRol(1);

        directorUe1 = new Usuario();
        directorUe1.setIdUsuario(4);
        directorUe1.setNombres("Víctor");
        directorUe1.setApellidos("Morales");
        directorUe1.setRol(4);
        directorUe1.setUnidadEducativa(ue1);

        directorUe2 = new Usuario();
        directorUe2.setIdUsuario(7);
        directorUe2.setNombres("Carlos");
        directorUe2.setApellidos("Quispe");
        directorUe2.setRol(4);
        directorUe2.setUnidadEducativa(ue2);

        Ambiente aula = new Ambiente();
        aula.setIdAmbiente(101);
        aula.setUnidadEducativa(ue1);

        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(501);
        activo.setAmbiente(aula);

        bajaAbierta = new HistorialMovimiento();
        bajaAbierta.setIdMovimiento(100);
        bajaAbierta.setActivoFijo(activo);
        bajaAbierta.setEstadoMovimiento(1);
        bajaAbierta.setFechaHoraMovimiento(LocalDateTime.now());

        incorpAbierta = new SolicitudIncorporacion();
        incorpAbierta.setIdSolicitudInc(200);
        incorpAbierta.setUnidadEducativa(ue1);
        incorpAbierta.setUsuarioDirector(4);
        incorpAbierta.setEstadoTramite(1);
        incorpAbierta.setFechaRegistro(LocalDateTime.now());
    }

    @Test
    void testSubirMultiplesFormatosValidos_SincronizaPrimerPdfYCalculaSha256() {
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorUe1));
        when(historialMovimientoRepository.findById(100)).thenReturn(Optional.of(bajaAbierta));
        when(adjuntoRepository.countByHistorialMovimiento_IdMovimientoAndMarcaBajaFalse(100)).thenReturn(0L);
        when(adjuntoRepository.save(any(DocumentoAdjuntoTramite.class))).thenAnswer(inv -> {
            DocumentoAdjuntoTramite d = inv.getArgument(0);
            d.setIdAdjunto(1L);
            return d;
        });

        byte[] pdfBytes = "%PDF-1.4 Informe técnico".getBytes(StandardCharsets.ISO_8859_1);
        DocumentoAdjuntoDTO resPdf = service.subirAdjuntoBaja(
                100, pdfBytes, "informe.pdf", "INFORME_TECNICO", "Informe inicial", 4);

        assertEquals("application/pdf", resPdf.getContentType());
        assertNotNull(resPdf.getHashSha256());
        assertEquals(64, resPdf.getHashSha256().length());
        assertFalse(Boolean.TRUE.equals(resPdf.getEsLegado()));
        // Sincronización con expediente_pdf legado
        assertNotNull(bajaAbierta.getExpedientePdf());
        assertEquals("informe.pdf", bajaAbierta.getExpedienteNombreArchivo());
        verify(historialMovimientoRepository, times(1)).save(bajaAbierta);

        // Validar firmas mágicas de JPEG, PNG y WebP
        assertEquals("image/jpeg", DocumentoAdjuntoServiceImpl.validarYDetectarContentType(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00}));
        assertEquals("image/png", DocumentoAdjuntoServiceImpl.validarYDetectarContentType(new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D}));
        assertEquals("image/webp", DocumentoAdjuntoServiceImpl.validarYDetectarContentType("RIFF1234WEBP".getBytes(StandardCharsets.ISO_8859_1)));
    }

    @Test
    void testRechazos400_FormatoInvalido_Limite10Adjuntos_TramiteCerrado() {
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorUe1));
        when(historialMovimientoRepository.findById(100)).thenReturn(Optional.of(bajaAbierta));

        // 1. Archivo inválido (sin firma mágica)
        when(adjuntoRepository.countByHistorialMovimiento_IdMovimientoAndMarcaBajaFalse(100)).thenReturn(0L);
        assertThrows(IllegalArgumentException.class, () -> service.subirAdjuntoBaja(
                100, "TEXTO_PLANO_FALSO".getBytes(StandardCharsets.UTF_8), "falso.pdf", "OTRO_RESPALDO", null, 4));

        // 2. Límite máximo de 10 adjuntos activos
        when(adjuntoRepository.countByHistorialMovimiento_IdMovimientoAndMarcaBajaFalse(100)).thenReturn(10L);
        byte[] pdfBytes = "%PDF-1.4 ok".getBytes(StandardCharsets.ISO_8859_1);
        IllegalArgumentException exLim = assertThrows(IllegalArgumentException.class, () -> service.subirAdjuntoBaja(
                100, pdfBytes, "extra.pdf", "OTRO_RESPALDO", null, 4));
        assertTrue(exLim.getMessage().contains("10"));

        // 3. Trámite cerrado definitivamente (estado 4) -> Director bloqueado
        bajaAbierta.setEstadoMovimiento(4);
        assertThrows(IllegalArgumentException.class, () -> service.subirAdjuntoBaja(
                100, pdfBytes, "tarde.pdf", "OTRO_RESPALDO", null, 4));
    }

    @Test
    void testRetrocompatibilidadLegado_RetornaItemVirtualSinDuplicarBytes() {
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));

        // 1. Baja con expediente_pdf legado y 0 adjuntos en nueva tabla
        bajaAbierta.setExpedientePdf("%PDF-1.4 legado".getBytes(StandardCharsets.ISO_8859_1));
        bajaAbierta.setExpedienteNombreArchivo("expediente_antiguo.pdf");
        when(historialMovimientoRepository.findById(100)).thenReturn(Optional.of(bajaAbierta));
        when(adjuntoRepository.findByHistorialMovimiento_IdMovimientoAndMarcaBajaFalseOrderByFechaSubidaAsc(100))
                .thenReturn(Collections.emptyList());

        List<DocumentoAdjuntoDTO> adjBaja = service.listarAdjuntosBaja(100, 1);
        assertEquals(1, adjBaja.size());
        assertTrue(Boolean.TRUE.equals(adjBaja.get(0).getEsLegado()));
        assertNull(adjBaja.get(0).getIdAdjunto());
        assertEquals("expediente_antiguo.pdf", adjBaja.get(0).getNombreArchivo());

        // 2. Incorporación con documento_acta legado y 0 adjuntos en nueva tabla
        incorpAbierta.setDocumentoActa("%PDF-1.4 acta donacion".getBytes(StandardCharsets.ISO_8859_1));
        when(solicitudIncorporacionRepository.findById(200)).thenReturn(Optional.of(incorpAbierta));
        when(adjuntoRepository.findBySolicitudIncorporacion_IdSolicitudIncAndMarcaBajaFalseOrderByFechaSubidaAsc(200))
                .thenReturn(Collections.emptyList());

        List<DocumentoAdjuntoDTO> adjInc = service.listarAdjuntosIncorporacion(200, 1);
        assertEquals(1, adjInc.size());
        assertTrue(Boolean.TRUE.equals(adjInc.get(0).getEsLegado()));
        assertEquals("Acta / Respaldo Principal", adjInc.get(0).getTipoDocumento());
    }

    @Test
    void testRbacEstricto403_OtroColegioBloqueado_YEliminacionLogicaPermitida() {
        when(historialMovimientoRepository.findById(100)).thenReturn(Optional.of(bajaAbierta));

        // Director de otro colegio (UE 20) -> SecurityException 403 al listar y al subir
        when(usuarioRepository.findById(7)).thenReturn(Optional.of(directorUe2));
        assertThrows(SecurityException.class, () -> service.listarAdjuntosBaja(100, 7));
        assertThrows(SecurityException.class, () -> service.subirAdjuntoBaja(
                100, "%PDF-1.4 test".getBytes(StandardCharsets.ISO_8859_1), "doc.pdf", "OTRO_RESPALDO", null, 7));

        // Director de UE 10 sí puede eliminar lógicamente un adjunto
        DocumentoAdjuntoTramite adj = DocumentoAdjuntoTramite.builder()
                .idAdjunto(55L)
                .historialMovimiento(bajaAbierta)
                .marcaBaja(false)
                .build();
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorUe1));
        when(adjuntoRepository.findById(55L)).thenReturn(Optional.of(adj));

        service.eliminarAdjuntoBaja(100, 55L, 4);
        assertTrue(Boolean.TRUE.equals(adj.getMarcaBaja()));
        verify(adjuntoRepository, times(1)).save(adj);
    }

    @Test
    void testSubirLote2PdfsY1Imagen_EmisorEnAmbienteCompartidoMismoPredioYDescarga() {
        SieInfraestructura predioCompartido = new SieInfraestructura();
        predioCompartido.setIdSieInfraestructura(1);
        predioCompartido.setUeResponsable(ue1);
        ue1.setSieInfraestructura(predioCompartido);
        ue2.setSieInfraestructura(predioCompartido);

        Ambiente aulaCompartida = new Ambiente();
        aulaCompartida.setIdAmbiente(202);
        aulaCompartida.setUnidadEducativa(null); // Ambiente compartido
        aulaCompartida.setSieInfraestructura(predioCompartido);

        ActivoFijo activoCompartido = new ActivoFijo();
        activoCompartido.setIdActivo(601);
        activoCompartido.setAmbiente(aulaCompartida);

        HistorialMovimiento reporteCompartido = new HistorialMovimiento();
        reporteCompartido.setIdMovimiento(300);
        reporteCompartido.setActivoFijo(activoCompartido);
        reporteCompartido.setUsuarioEmisor(7); // Director de UE 2 (mismo predio SIE 1)
        reporteCompartido.setEstadoMovimiento(1);
        reporteCompartido.setFechaHoraMovimiento(LocalDateTime.now());

        when(usuarioRepository.findById(7)).thenReturn(Optional.of(directorUe2));
        when(historialMovimientoRepository.findById(300)).thenReturn(Optional.of(reporteCompartido));
        when(adjuntoRepository.countByHistorialMovimiento_IdMovimientoAndMarcaBajaFalse(300)).thenReturn(0L, 1L, 2L);

        final long[] seq = {10L};
        when(adjuntoRepository.save(any(DocumentoAdjuntoTramite.class))).thenAnswer(inv -> {
            DocumentoAdjuntoTramite d = inv.getArgument(0);
            d.setIdAdjunto(seq[0]++);
            return d;
        });

        byte[] pdf1 = "%PDF-1.4 Informe tecnico".getBytes(StandardCharsets.ISO_8859_1);
        byte[] pdf2 = "%PDF-1.4 Denuncia policial".getBytes(StandardCharsets.ISO_8859_1);
        byte[] jpg = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00};

        List<DocumentoAdjuntoDTO> guardados = service.subirAdjuntosBajaLote(
                300,
                List.of(
                        new DocumentoAdjuntoService.ArchivoEntrada(pdf1, "informe.pdf", "INFORME_TECNICO", "Informe de daño"),
                        new DocumentoAdjuntoService.ArchivoEntrada(pdf2, "denuncia.pdf", "DENUNCIA_POLICIAL", "Denuncia FELCC"),
                        new DocumentoAdjuntoService.ArchivoEntrada(jpg, "foto_extra.jpg", "FOTOGRAFIA_ADICIONAL", "Vista lateral")
                ),
                7);

        assertEquals(3, guardados.size());
        assertEquals("application/pdf", guardados.get(0).getContentType());
        assertEquals("application/pdf", guardados.get(1).getContentType());
        assertEquals("image/jpeg", guardados.get(2).getContentType());
        assertNotNull(reporteCompartido.getExpedientePdf());
        assertEquals("informe.pdf", reporteCompartido.getExpedienteNombreArchivo());

        DocumentoAdjuntoTramite entityJpg = DocumentoAdjuntoTramite.builder()
                .idAdjunto(12L)
                .historialMovimiento(reporteCompartido)
                .nombreArchivo("foto_extra.jpg")
                .contentType("image/jpeg")
                .archivoBytes(jpg)
                .marcaBaja(false)
                .build();
        when(adjuntoRepository.findById(12L)).thenReturn(Optional.of(entityJpg));

        DocumentoAdjuntoService.DescargaAdjuntoResult descarga = service.descargarAdjuntoBaja(300, 12L, 7);
        assertEquals("image/jpeg", descarga.contentType());
        assertArrayEquals(jpg, descarga.bytes());
    }
}
