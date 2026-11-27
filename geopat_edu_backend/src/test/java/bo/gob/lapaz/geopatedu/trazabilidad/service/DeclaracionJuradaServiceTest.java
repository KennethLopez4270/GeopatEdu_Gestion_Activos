package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.CierreSelladoDeclaracionDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionJuradaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionJuradaDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DeclaracionJurada;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DetalleDeclaracionActivo;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DeclaracionJuradaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DetalleDeclaracionActivoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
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

    @Mock
    private bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository ambienteRepository;

    @Mock
    private RelevoCustodiaRepository relevoCustodiaRepository;

    @InjectMocks
    private DeclaracionJuradaServiceImpl declaracionJuradaService;

    private Usuario crearUsuarioActivo(Integer idUsuario, Integer idRol) {
        Usuario u = new Usuario();
        u.setIdUsuario(idUsuario);
        u.setNombres("Director");
        u.setApellidos("Titular");
        u.setMarcaBaja(false);
        u.setRol(idRol);
        return u;
    }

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
                .documentoSellado("%PDF-1.4 sellado bytes".getBytes())
                .build();

        when(declaracionJuradaRepository.findById(1)).thenReturn(Optional.of(d));
        when(usuarioRepository.findById(5)).thenReturn(Optional.of(crearUsuarioActivo(5, 4)));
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

    @Test
    void testGenerarCierreGestionAnual_Alcance1_Exitoso() {
        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setCodigoSieInfraestructura("SIE-001");

        bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ueResp = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
        ueResp.setIdUe(99);
        infra.setUeResponsable(ueResp); // Otra UE es la responsable

        bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
        ue.setIdUe(10);
        ue.setNombreColegio("Colegio Tarde");
        ue.setSieInfraestructura(infra);
        ue.setUsuarioDirectorTitularActual(4);

        Ambiente ambExclusivo = new Ambiente();
        ambExclusivo.setIdAmbiente(1);
        ambExclusivo.setTipoUso(1);
        ambExclusivo.setUnidadEducativa(ue);

        ActivoFijo activoExclusivo = new ActivoFijo();
        activoExclusivo.setIdActivo(101);
        activoExclusivo.setCodigoPatrimonial("PAT-EXCL-101");
        activoExclusivo.setAmbiente(ambExclusivo);
        activoExclusivo.setEstadoFisico(701);
        activoExclusivo.setEsOperativo(true);

        bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionCierreAnualCreateDTO dto = bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionCierreAnualCreateDTO.builder()
                .idUe(10)
                .usuarioDirector(4)
                .gestion(2026)
                .tipoAlcance(1) // Solo exclusivos
                .observacion("Cierre anual turno tarde")
                .build();

        when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ue));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(crearUsuarioActivo(4, 4)));
        when(declaracionJuradaRepository.findByUnidadEducativa_IdUeAndGestion(10, 2026)).thenReturn(List.of());
        when(activoFijoRepository.findActivosExclusivosPorUe(10)).thenReturn(List.of(activoExclusivo));
        when(declaracionJuradaRepository.findBySieInfraestructura_IdSieInfraestructuraAndGestion(1, 2026)).thenReturn(List.of());
        when(generadorPdfService.generarPdfDeclaracionJuradaAnual(any(), any(), any(), any())).thenReturn("PDF".getBytes());
        when(declaracionJuradaRepository.save(any(DeclaracionJurada.class))).thenAnswer(i -> {
            DeclaracionJurada d = i.getArgument(0);
            d.setIdDeclaracion(1);
            return d;
        });
        when(detalleDeclaracionActivoRepository.save(any(DetalleDeclaracionActivo.class))).thenAnswer(i -> i.getArgument(0));

        DeclaracionJuradaDTO res = declaracionJuradaService.generarCierreGestionAnual(dto);

        assertNotNull(res);
        assertEquals(1, res.getTipoAlcance());
        assertEquals("Solo Bienes Exclusivos", res.getNombreAlcance());
        assertEquals(1, res.getTotalActivosValidados());
        verify(declaracionJuradaRepository).save(any(DeclaracionJurada.class));
    }

    @Test
    void testGenerarCierreGestionAnual_Alcance2_NoResponsable_LanzaExcepcion() {
        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);

        bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ueResp = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
        ueResp.setIdUe(99);
        infra.setUeResponsable(ueResp); // Otra UE es la responsable

        bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
        ue.setIdUe(10);
        ue.setSieInfraestructura(infra);
        ue.setUsuarioDirectorTitularActual(4);

        bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionCierreAnualCreateDTO dto = bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionCierreAnualCreateDTO.builder()
                .idUe(10)
                .usuarioDirector(4)
                .gestion(2026)
                .tipoAlcance(2) // Solo compartidos no permitido para UE no responsable
                .build();

        when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ue));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(crearUsuarioActivo(4, 4)));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> declaracionJuradaService.generarCierreGestionAnual(dto));
        assertTrue(ex.getMessage().contains("responsable de bienes compartidos"));
    }

    @Test
    void testGenerarCierreGestionAnual_Alcance3_NoResponsable_LanzaExcepcion() {
        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);

        bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ueResp = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
        ueResp.setIdUe(99);
        infra.setUeResponsable(ueResp); // Otra UE es la responsable

        bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
        ue.setIdUe(10);
        ue.setSieInfraestructura(infra);
        ue.setUsuarioDirectorTitularActual(4);

        bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionCierreAnualCreateDTO dto = bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionCierreAnualCreateDTO.builder()
                .idUe(10)
                .usuarioDirector(4)
                .gestion(2026)
                .tipoAlcance(3) // Completa no permitido para UE no responsable
                .build();

        when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ue));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(crearUsuarioActivo(4, 4)));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> declaracionJuradaService.generarCierreGestionAnual(dto));
        assertTrue(ex.getMessage().contains("responsable de bienes compartidos"));
    }


    @Test
    void testGenerarCierreGestionAnual_Alcance3_ConActasPrevias_LanzaExcepcion() {
        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);

        bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
        ue.setIdUe(10);
        ue.setSieInfraestructura(infra);
        ue.setUsuarioDirectorTitularActual(4);
        infra.setUeResponsable(ue); // Es la responsable

        DeclaracionJurada actaPrevia = new DeclaracionJurada();
        actaPrevia.setIdDeclaracion(1);
        actaPrevia.setTipoAlcance(1); // Ya tiene acta de alcance 1
        actaPrevia.setEstadoDeclaracion(1);

        bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionCierreAnualCreateDTO dto = bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionCierreAnualCreateDTO.builder()
                .idUe(10)
                .usuarioDirector(4)
                .gestion(2026)
                .tipoAlcance(3) // Intenta completa habiendo emitido parcial
                .build();

        when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ue));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(crearUsuarioActivo(4, 4)));
        when(declaracionJuradaRepository.findByUnidadEducativa_IdUeAndGestion(10, 2026))
                .thenReturn(List.of(actaPrevia));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> declaracionJuradaService.generarCierreGestionAnual(dto));
        assertTrue(ex.getMessage().contains("declaraciones parciales"));
    }

    @Test
    void testGenerarCierreGestionAnual_SolapamientoActivos_LanzaExcepcion() {
        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);

        bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
        ue.setIdUe(10);
        ue.setSieInfraestructura(infra);
        ue.setUsuarioDirectorTitularActual(4);
        infra.setUeResponsable(ue);

        Ambiente ambExclusivo = new Ambiente();
        ambExclusivo.setIdAmbiente(1);
        ambExclusivo.setTipoUso(1);

        ActivoFijo activoSolapado = new ActivoFijo();
        activoSolapado.setIdActivo(101);
        activoSolapado.setCodigoPatrimonial("PAT-SOLAP-101");
        activoSolapado.setAmbiente(ambExclusivo);

        DeclaracionJurada actaExistente = new DeclaracionJurada();
        actaExistente.setIdDeclaracion(5);
        actaExistente.setEstadoDeclaracion(1);

        DetalleDeclaracionActivo detalleExistente = new DetalleDeclaracionActivo();
        detalleExistente.setActivoFijo(activoSolapado);
        detalleExistente.setDeclaracionJurada(actaExistente);

        bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionCierreAnualCreateDTO dto = bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionCierreAnualCreateDTO.builder()
                .idUe(10)
                .usuarioDirector(4)
                .gestion(2026)
                .tipoAlcance(1)
                .build();

        when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ue));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(crearUsuarioActivo(4, 4)));
        when(declaracionJuradaRepository.findByUnidadEducativa_IdUeAndGestion(10, 2026)).thenReturn(List.of());
        when(activoFijoRepository.findActivosExclusivosPorUe(10)).thenReturn(List.of(activoSolapado));
        when(declaracionJuradaRepository.findBySieInfraestructura_IdSieInfraestructuraAndGestion(1, 2026))
                .thenReturn(List.of(actaExistente));
        when(detalleDeclaracionActivoRepository.findByDeclaracionJurada_IdDeclaracion(5))
                .thenReturn(List.of(detalleExistente));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> declaracionJuradaService.generarCierreGestionAnual(dto));
        assertTrue(ex.getMessage().contains("Solapamiento de inventario"));
    }

    @Test
    void testObtenerCuadreInventarioEdificio_Exitoso() {
        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setCodigoSieInfraestructura("SIE-001");
        infra.setNombreEdificio("Edificio Copacabana");

        bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ueResp = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
        ueResp.setIdUe(10);
        ueResp.setNombreColegio("Colegio Copacabana Mañana");
        infra.setUeResponsable(ueResp);

        Ambiente ambExcl = new Ambiente();
        ambExcl.setIdAmbiente(1);
        ambExcl.setTipoUso(1);

        Ambiente ambComp = new Ambiente();
        ambComp.setIdAmbiente(2);
        ambComp.setTipoUso(2);

        ActivoFijo a1 = new ActivoFijo();
        a1.setIdActivo(1);
        a1.setCodigoPatrimonial("PAT-001");
        a1.setAmbiente(ambExcl);

        ActivoFijo a2 = new ActivoFijo();
        a2.setIdActivo(2);
        a2.setCodigoPatrimonial("PAT-002");
        a2.setAmbiente(ambComp);

        DeclaracionJurada dec = new DeclaracionJurada();
        dec.setIdDeclaracion(100);
        dec.setUnidadEducativa(ueResp);
        dec.setGestion(2026);
        dec.setTipoAlcance(3); // Completa
        dec.setTotalActivosValidados(2);
        dec.setEstadoDeclaracion(1);

        DetalleDeclaracionActivo det1 = new DetalleDeclaracionActivo();
        det1.setActivoFijo(a1);
        DetalleDeclaracionActivo det2 = new DetalleDeclaracionActivo();
        det2.setActivoFijo(a2);

        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
        when(activoFijoRepository.findByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalse(1))
                .thenReturn(List.of(a1, a2));
        when(declaracionJuradaRepository.findBySieInfraestructura_IdSieInfraestructuraAndGestion(1, 2026))
                .thenReturn(List.of(dec));
        when(detalleDeclaracionActivoRepository.findByDeclaracionJurada_IdDeclaracion(100))
                .thenReturn(List.of(det1, det2));

        bo.gob.lapaz.geopatedu.trazabilidad.dto.CuadreInventarioEdificioDTO cuadre =
                declaracionJuradaService.obtenerCuadreInventarioEdificio(1, 2026);

        assertNotNull(cuadre);
        assertEquals(2, cuadre.getTotalActivosFisicos());
        assertEquals(2, cuadre.getTotalActivosDeclarados());
        assertTrue(cuadre.getEstaCuadrado());
        assertEquals(0, cuadre.getDiferencia());
        assertTrue(cuadre.getActivosFaltantes().isEmpty());
        assertTrue(cuadre.getActivosSobrantes().isEmpty());
        assertEquals(1, cuadre.getCantidadActas());
    }

    @Test
    void testGenerarCierreGestionAnual_DirectorSalienteNoTitular_LanzaSecurityException() {
        bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
        ue.setIdUe(10);
        ue.setNombreColegio("U.E. República de Cuba");
        ue.setUsuarioDirectorTitularActual(15); // Titular actual es 15

        bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionCierreAnualCreateDTO dto =
                bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionCierreAnualCreateDTO.builder()
                        .idUe(10)
                        .usuarioDirector(4) // Usuario 4 intenta firmar siendo saliente
                        .gestion(2026)
                        .tipoAlcance(1)
                        .build();

        when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ue));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(crearUsuarioActivo(4, 4)));

        SecurityException ex = assertThrows(SecurityException.class, () ->
                declaracionJuradaService.generarCierreGestionAnual(dto)
        );

        assertTrue(ex.getMessage().contains("Acceso denegado: Únicamente el Director Titular en ejercicio"));
    }
}
