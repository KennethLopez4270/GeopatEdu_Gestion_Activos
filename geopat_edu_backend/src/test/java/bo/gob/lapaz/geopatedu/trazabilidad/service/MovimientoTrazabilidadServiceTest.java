package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionGpsRequestDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionGpsResponseDTO;
import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.service.SieInfraestructuraService;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.HistorialMovimientoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.InspeccionGpsCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ReasignacionMasivaUbmDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionMovimientoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.SolicitudBajaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.TrasladoAmbienteCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.TraspasoCustodiaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.EvidenciaDigital;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.EvidenciaDigitalRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MovimientoTrazabilidadServiceTest {

    @Mock
    private HistorialMovimientoRepository historialMovimientoRepository;

    @Mock
    private EvidenciaDigitalRepository evidenciaDigitalRepository;

    @Mock
    private ActivoFijoRepository activoFijoRepository;

    @Mock
    private AmbienteRepository ambienteRepository;

    @Mock
    private SieInfraestructuraService sieInfraestructuraService;

    @Mock
    private NotificacionService notificacionService;

    @Mock
    private BitacoraAuditoriaService bitacoraAuditoriaService;

    @Mock
    private bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository unidadEducativaRepository;

    @Mock
    private bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository usuarioRepository;

    @Mock
    private bo.gob.lapaz.geopatedu.trazabilidad.service.GeneradorPdfService generadorPdfService;

    @Mock
    private bo.gob.lapaz.geopatedu.trazabilidad.repository.DeclaracionJuradaRepository declaracionJuradaRepository;

    @InjectMocks
    private MovimientoTrazabilidadServiceImpl movimientoTrazabilidadService;

    @Test
    void testRegistrarInspeccionInSitu_Success() {
        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);

        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(1);
        amb.setSieInfraestructura(infra);

        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(10);
        activo.setCodigoPatrimonial("PAT-001");
        activo.setAmbiente(amb);
        activo.setEstadoFisico(701);

        InspeccionGpsCreateDTO dto = InspeccionGpsCreateDTO.builder()
                .idActivo(10)
                .usuarioInspector(2)
                .latitud(-16.500)
                .longitud(-68.132)
                .nuevoEstadoFisico(702)
                .observaciones("Verificado")
                .build();

        ValidacionGpsResponseDTO gpsResp = ValidacionGpsResponseDTO.builder()
                .dentroDelPerimetro(true)
                .build();

        when(activoFijoRepository.findById(10)).thenReturn(Optional.of(activo));
        when(sieInfraestructuraService.validarPerimetroGps(any(ValidacionGpsRequestDTO.class))).thenReturn(gpsResp);
        when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(i -> {
            HistorialMovimiento m = i.getArgument(0);
            m.setIdMovimiento(100);
            return m;
        });

        HistorialMovimientoDTO res = movimientoTrazabilidadService.registrarInspeccionInSitu(dto);

        assertNotNull(res);
        assertEquals(100, res.getIdMovimiento());
        assertEquals(702, activo.getEstadoFisico());
        verify(bitacoraAuditoriaService).registrarEvento(any(BitacoraCreateDTO.class));
    }

    @Test
    void testRegistrarInspeccionInSitu_OutsideGeofence_ThrowsException() {
        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);

        Ambiente amb = new Ambiente();
        amb.setSieInfraestructura(infra);

        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(10);
        activo.setCodigoPatrimonial("PAT-001");
        activo.setAmbiente(amb);

        InspeccionGpsCreateDTO dto = InspeccionGpsCreateDTO.builder()
                .idActivo(10)
                .usuarioInspector(2)
                .latitud(-16.600)
                .longitud(-68.132)
                .nuevoEstadoFisico(702)
                .build();

        ValidacionGpsResponseDTO gpsResp = ValidacionGpsResponseDTO.builder()
                .dentroDelPerimetro(false)
                .build();

        when(activoFijoRepository.findById(10)).thenReturn(Optional.of(activo));
        when(sieInfraestructuraService.validarPerimetroGps(any(ValidacionGpsRequestDTO.class))).thenReturn(gpsResp);

        assertThrows(IllegalStateException.class, () -> movimientoTrazabilidadService.registrarInspeccionInSitu(dto));
        verify(notificacionService).crearNotificacion(any(NotificacionCreateDTO.class));
    }

    @Test
    void testRegistrarInspeccionInSitu_IrreparableWithoutPhoto_ThrowsException() {
        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);

        Ambiente amb = new Ambiente();
        amb.setSieInfraestructura(infra);

        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(10);
        activo.setAmbiente(amb);

        InspeccionGpsCreateDTO dto = InspeccionGpsCreateDTO.builder()
                .idActivo(10)
                .usuarioInspector(2)
                .latitud(-16.500)
                .longitud(-68.132)
                .nuevoEstadoFisico(4) // 4 = Irreparable
                .archivoFotografia(null)
                .build();

        ValidacionGpsResponseDTO gpsResp = ValidacionGpsResponseDTO.builder()
                .dentroDelPerimetro(true)
                .build();

        when(activoFijoRepository.findById(10)).thenReturn(Optional.of(activo));
        when(sieInfraestructuraService.validarPerimetroGps(any(ValidacionGpsRequestDTO.class))).thenReturn(gpsResp);

        assertThrows(IllegalArgumentException.class, () -> movimientoTrazabilidadService.registrarInspeccionInSitu(dto));
    }

    @Test
    void testSolicitarTrasladoAmbiente_SuccessDirectorImmediate() {
        Ambiente destino = new Ambiente();
        destino.setIdAmbiente(2);
        destino.setNivelEscolar(2); // Primaria

        CatalogoBien cat = new CatalogoBien();
        cat.setNivelRecomendado(2); // Primaria

        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(5);
        activo.setEstadoLegal(1);
        activo.setCatalogoBien(cat);

        TrasladoAmbienteCreateDTO dto = TrasladoAmbienteCreateDTO.builder()
                .idActivo(5)
                .idAmbienteDestino(2)
                .usuarioSolicitante(10)
                .esDirectorCustodio(true)
                .build();

        when(activoFijoRepository.findById(5)).thenReturn(Optional.of(activo));
        when(ambienteRepository.findById(2)).thenReturn(Optional.of(destino));
        when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(i -> i.getArgument(0));

        HistorialMovimientoDTO res = movimientoTrazabilidadService.solicitarTrasladoAmbiente(dto);

        assertNotNull(res);
        assertEquals(4, res.getEstadoMovimiento()); // 4 = Aprobado inmediato
        assertEquals(destino, activo.getAmbiente());
    }

    @Test
    void testSolicitarTrasladoAmbiente_FrozenByBaja_ThrowsException() {
        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(5);
        activo.setEstadoLegal(3); // 3 = Congelado por trámite de baja

        TrasladoAmbienteCreateDTO dto = TrasladoAmbienteCreateDTO.builder()
                .idActivo(5)
                .idAmbienteDestino(2)
                .build();

        when(activoFijoRepository.findById(5)).thenReturn(Optional.of(activo));
        when(ambienteRepository.findById(2)).thenReturn(Optional.of(new Ambiente()));

        assertThrows(IllegalStateException.class, () -> movimientoTrazabilidadService.solicitarTrasladoAmbiente(dto));
    }

    @Test
    void testSolicitarTrasladoAmbiente_IncompatibleLevel_ThrowsException() {
        Ambiente destino = new Ambiente();
        destino.setIdAmbiente(2);
        destino.setNivelEscolar(3); // 3 = Secundaria

        CatalogoBien cat = new CatalogoBien();
        cat.setNivelRecomendado(1); // 1 = Inicial

        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(5);
        activo.setEstadoLegal(1);
        activo.setCatalogoBien(cat);

        TrasladoAmbienteCreateDTO dto = TrasladoAmbienteCreateDTO.builder()
                .idActivo(5)
                .idAmbienteDestino(2)
                .build();

        when(activoFijoRepository.findById(5)).thenReturn(Optional.of(activo));
        when(ambienteRepository.findById(2)).thenReturn(Optional.of(destino));

        assertThrows(IllegalArgumentException.class, () -> movimientoTrazabilidadService.solicitarTrasladoAmbiente(dto));
    }

    @Test
    void testIniciarTraspasoCustodia() {
        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(1);

        TraspasoCustodiaCreateDTO dto = TraspasoCustodiaCreateDTO.builder()
                .idsActivos(List.of(1))
                .usuarioEmisor(10)
                .usuarioReceptor(12)
                .build();

        when(activoFijoRepository.findById(1)).thenReturn(Optional.of(activo));
        when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(i -> i.getArgument(0));

        List<HistorialMovimientoDTO> list = movimientoTrazabilidadService.iniciarTraspasoCustodia(dto);

        assertEquals(1, list.size());
        assertEquals(2, activo.getEstadoLegal()); // 2 = Custodia Pendiente
        verify(notificacionService).crearNotificacion(any(NotificacionCreateDTO.class));
    }

    @Test
    void testEjecutarReasignacionMasivaUbm_Success() {
        ActivoFijo a1 = new ActivoFijo();
        a1.setIdActivo(1);
        a1.setUsuarioCustodio(10);

        ActivoFijo a2 = new ActivoFijo();
        a2.setIdActivo(2);
        a2.setUsuarioCustodio(10);

        ReasignacionMasivaUbmDTO dto = ReasignacionMasivaUbmDTO.builder()
                .idSieInfraestructura(1)
                .usuarioAnterior(10)
                .nuevoUsuarioCustodio(15)
                .usuarioAutorizadorUbm(2)
                .nroResolucionRespaldo("RES-2026-001")
                .build();

        when(activoFijoRepository.findByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalse(1))
                .thenReturn(List.of(a1, a2));

        int total = movimientoTrazabilidadService.ejecutarReasignacionMasivaUbm(dto);

        assertEquals(2, total);
        assertEquals(15, a1.getUsuarioCustodio());
        assertEquals(15, a2.getUsuarioCustodio());
        verify(bitacoraAuditoriaService).registrarEvento(any(BitacoraCreateDTO.class));
    }

    @Test
    void testSolicitarBajaActivo_Success() {
        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(1);
        activo.setCodigoPatrimonial("PAT-001");

        SolicitudBajaCreateDTO dto = SolicitudBajaCreateDTO.builder()
                .idActivo(1)
                .usuarioEmisor(10)
                .esDirectorCustodio(true)
                .observaciones("Destruido")
                .archivoFotografia(new byte[]{1, 2, 3})
                .build();

        when(activoFijoRepository.findById(1)).thenReturn(Optional.of(activo));
        when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(i -> {
            HistorialMovimiento m = i.getArgument(0);
            m.setIdMovimiento(10);
            return m;
        });

        HistorialMovimientoDTO res = movimientoTrazabilidadService.solicitarBajaActivo(dto);

        assertNotNull(res);
        assertEquals(4, activo.getEstadoFisico()); // Daño grave / irreparable
        assertEquals(false, activo.getEsOperativo()); // Inoperativo de inmediato
        assertEquals(3, activo.getEstadoLegal()); // Congelado por baja
        verify(evidenciaDigitalRepository).save(any(EvidenciaDigital.class));
        verify(notificacionService).crearNotificacion(any(NotificacionCreateDTO.class));
    }

    @Test
    void testProcesarAutorizacionMovimiento_AprobadoTraslado() {
        Ambiente destino = new Ambiente();
        destino.setIdAmbiente(5);

        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(1);

        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setIdMovimiento(10);
        mov.setActivoFijo(activo);
        mov.setTipoMovimiento(2); // Traslado
        mov.setAmbienteDestino(destino);
        mov.setEstadoMovimiento(1);

        when(historialMovimientoRepository.findById(10)).thenReturn(Optional.of(mov));
        when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(i -> i.getArgument(0));

        ResolucionMovimientoDTO dto = ResolucionMovimientoDTO.builder()
                .usuarioAutorizador(2)
                .aprobado(true)
                .build();

        HistorialMovimientoDTO res = movimientoTrazabilidadService.procesarAutorizacionMovimiento(10, dto);

        assertNotNull(res);
        assertEquals(4, res.getEstadoMovimiento());
        assertEquals(destino, activo.getAmbiente());
    }

    @Test
    void testProcesarAutorizacionMovimiento_AprobadoBajaDefinitiva() {
        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(1);
        activo.setEstadoLegal(3);

        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setIdMovimiento(10);
        mov.setActivoFijo(activo);
        mov.setTipoMovimiento(6); // Baja

        when(historialMovimientoRepository.findById(10)).thenReturn(Optional.of(mov));
        when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(i -> i.getArgument(0));

        ResolucionMovimientoDTO dto = ResolucionMovimientoDTO.builder()
                .usuarioAutorizador(2)
                .aprobado(true)
                .nuevoEstadoMovimiento(4)
                .nroResolucionRespaldo("RES-BAJA-2026")
                .build();

        HistorialMovimientoDTO res = movimientoTrazabilidadService.procesarAutorizacionMovimiento(10, dto);

        assertNotNull(res);
        assertEquals(4, res.getEstadoMovimiento());
        assertEquals(4, activo.getEstadoLegal()); // Baja definitiva
        assertTrue(activo.getMarcaBaja());
    }

    @Test
    void testProcesarAutorizacionMovimiento_ConDocumentoSellado() {
        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(1);

        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setIdMovimiento(10);
        mov.setActivoFijo(activo);
        mov.setTipoMovimiento(3); // Traspaso
        mov.setUsuarioReceptor(12);

        when(historialMovimientoRepository.findById(10)).thenReturn(Optional.of(mov));
        when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(i -> i.getArgument(0));

        ResolucionMovimientoDTO dto = ResolucionMovimientoDTO.builder()
                .usuarioAutorizador(2)
                .aprobado(true)
                .documentoRespaldoSellado("%PDF sellado".getBytes())
                .build();

        HistorialMovimientoDTO res = movimientoTrazabilidadService.procesarAutorizacionMovimiento(10, dto);

        assertNotNull(res);
        assertEquals(4, res.getEstadoMovimiento());
        assertTrue(res.getEstaSellado());
        assertTrue(res.getTieneDocumentoSellado());
    }

    @Test
    void testObtenerDocumentoSelladoMovimiento_Success() {
        byte[] pdf = "%PDF-1.4 test".getBytes();
        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setIdMovimiento(10);
        mov.setEstaSellado(true);
        mov.setDocumentoRespaldoSellado(pdf);

        when(historialMovimientoRepository.findById(10)).thenReturn(Optional.of(mov));

        byte[] resultado = movimientoTrazabilidadService.obtenerDocumentoSelladoMovimiento(10);
        assertEquals(pdf, resultado);
    }

    @Test
    void testObtenerDocumentoSelladoMovimiento_NotSealed_ThrowsException() {
        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setIdMovimiento(10);
        mov.setEstaSellado(false);

        when(historialMovimientoRepository.findById(10)).thenReturn(Optional.of(mov));

        assertThrows(IllegalArgumentException.class, () -> movimientoTrazabilidadService.obtenerDocumentoSelladoMovimiento(10));
    }
}

