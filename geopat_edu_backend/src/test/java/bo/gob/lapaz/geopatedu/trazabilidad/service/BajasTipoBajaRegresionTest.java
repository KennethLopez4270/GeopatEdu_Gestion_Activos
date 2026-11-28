package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.dto.ActivoFijoDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.GestionAulaDTO;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.service.CatalogoActivoServiceImpl;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.entity.Concepto;
import bo.gob.lapaz.geopatedu.parametros.repository.ConceptoRepository;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.HistorialMovimientoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ReporteDanoCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionBajaUbmDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DocumentoAdjuntoTramiteRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BajasTipoBajaRegresionTest {

    @Mock private ActivoFijoRepository activoFijoRepository;
    @Mock private AmbienteRepository ambienteRepository;
    @Mock private UnidadEducativaRepository unidadEducativaRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private HistorialMovimientoRepository historialMovimientoRepository;
    @Mock private DocumentoAdjuntoTramiteRepository documentoAdjuntoTramiteRepository;
    @Mock private RelevoCustodiaRepository relevoCustodiaRepository;
    @Mock private NotificacionService notificacionService;
    @Mock private BitacoraAuditoriaService bitacoraAuditoriaService;
    @Mock private ConceptoRepository conceptoRepository;

    @InjectMocks
    private CatalogoActivoServiceImpl catalogoActivoService;

    @InjectMocks
    private MovimientoTrazabilidadServiceImpl movimientoTrazabilidadService;

    @Test
    void testGestionarActivoEnAula_IrreparableConTipoBajaValido_CongelaYCreaTramiteBaja() {
        CatalogoBien cat = new CatalogoBien();
        cat.setIdCatalogo(1);
        cat.setNombreBien("Computadora de Escritorio");
        cat.setCategoria(2);
        cat.setDescripcion("CPU Intel i5, 8GB RAM, monitor 21 pulgadas");

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(10);
        ue.setNombreColegio("U.E. Copacabana");

        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(5);
        amb.setNombreAmbiente("Laboratorio 1");
        amb.setUnidadEducativa(ue);

        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(50);
        activo.setCodigoPatrimonial("100000000000050");
        activo.setCatalogoBien(cat);
        activo.setAmbiente(amb);
        activo.setEstadoFisico(1);
        activo.setEsOperativo(true);
        activo.setEstadoLegal(1);
        activo.setMarcaBaja(false);
        activo.setUsuarioCustodio(4);

        Usuario director = new Usuario();
        director.setIdUsuario(4);
        director.setRol(4);
        director.setNombres("Víctor");
        director.setApellidos("Morales");

        Concepto tipoRobo = new Concepto();
        tipoRobo.setGrupoId(17);
        tipoRobo.setCodigo(3);
        tipoRobo.setDescripcion("Robo o Hurto");
        tipoRobo.setMarcaBaja(false);

        when(activoFijoRepository.findById(50)).thenReturn(Optional.of(activo));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
        when(conceptoRepository.existsByGrupoIdAndCodigoAndMarcaBajaFalse(17, 3)).thenReturn(true);
        when(conceptoRepository.findByGrupoIdAndCodigoAndMarcaBajaFalse(17, 3)).thenReturn(Optional.of(tipoRobo));
        when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(inv -> inv.getArgument(0));
        when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(inv -> inv.getArgument(0));

        GestionAulaDTO dto = GestionAulaDTO.builder()
                .estadoFisico(2) // Incluso en Regular, marcar Fuera de Uso (esOperativo=false) inicia trámite de baja
                .esOperativo(false)
                .observacion("Sustracción constatada con denuncia FELCC")
                .evidenciaFoto("data:image/jpeg;base64,AAA")
                .tipoBaja(3)
                .idUsuario(4)
                .build();

        ActivoFijoDTO res = catalogoActivoService.gestionarActivoEnAula(50, dto);

        assertEquals(3, activo.getEstadoLegal());
        assertFalse(activo.getEsOperativo());
        assertEquals(3, res.getTipoBaja());
        assertEquals("Robo o Hurto", res.getNombreTipoBaja());
        assertEquals("CPU Intel i5, 8GB RAM, monitor 21 pulgadas", res.getDescripcion());

        ArgumentCaptor<HistorialMovimiento> movCaptor = ArgumentCaptor.forClass(HistorialMovimiento.class);
        verify(historialMovimientoRepository).save(movCaptor.capture());
        assertEquals(6, movCaptor.getValue().getTipoMovimiento());
        assertEquals(1, movCaptor.getValue().getEstadoMovimiento());
        assertEquals(3, movCaptor.getValue().getTipoBaja());
    }

    @Test
    void testGestionarActivoEnAula_TipoBajaInexistente_RechazaConIllegalArgumentException() {
        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(51);
        activo.setMarcaBaja(false);
        when(activoFijoRepository.findById(51)).thenReturn(Optional.of(activo));
        when(conceptoRepository.existsByGrupoIdAndCodigoAndMarcaBajaFalse(17, 999)).thenReturn(false);

        GestionAulaDTO dto = GestionAulaDTO.builder()
                .estadoFisico(4)
                .tipoBaja(999)
                .idUsuario(4)
                .build();

        assertThrows(IllegalArgumentException.class, () -> catalogoActivoService.gestionarActivoEnAula(51, dto));
    }

    @Test
    void testResolverBajaUbm_ApruebaConTipoBajaValido_PersisteEnActivoYHistorialYResuelveDescripcion() {
        CatalogoBien cat = new CatalogoBien();
        cat.setIdCatalogo(2);
        cat.setNombreBien("Pizarra Acrílica Mural");
        cat.setCategoria(1);
        cat.setDescripcion("Pizarra acrílica 2.40m x 1.20m con marco de aluminio");

        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(60);
        activo.setCodigoPatrimonial("100000000000060");
        activo.setCatalogoBien(cat);
        activo.setEstadoLegal(3);
        activo.setMarcaBaja(false);
        activo.setUsuarioCustodio(4);

        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setIdMovimiento(900);
        mov.setActivoFijo(activo);
        mov.setTipoMovimiento(6);
        mov.setEstadoMovimiento(3);
        mov.setUsuarioEmisor(4);

        Concepto tipoSiniestro = new Concepto();
        tipoSiniestro.setGrupoId(17);
        tipoSiniestro.setCodigo(5);
        tipoSiniestro.setDescripcion("Siniestro o Caso Fortuito");
        tipoSiniestro.setMarcaBaja(false);

        Usuario ubm = new Usuario();
        ubm.setIdUsuario(1);
        ubm.setRol(1);
        ubm.setMarcaBaja(false);

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
        when(historialMovimientoRepository.findById(900)).thenReturn(Optional.of(mov));
        when(documentoAdjuntoTramiteRepository.existsByHistorialMovimiento_IdMovimientoAndMarcaBajaFalseAndContentTypeIgnoreCase(900, "application/pdf"))
                .thenReturn(true);
        when(conceptoRepository.existsByGrupoIdAndCodigoAndMarcaBajaFalse(17, 5)).thenReturn(true);
        when(conceptoRepository.findByGrupoIdAndCodigoAndMarcaBajaFalse(17, 5)).thenReturn(Optional.of(tipoSiniestro));
        when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(inv -> inv.getArgument(0));
        when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(inv -> inv.getArgument(0));

        ResolucionBajaUbmDTO dto = ResolucionBajaUbmDTO.builder()
                .idUsuarioUbm(1)
                .aprobado(true)
                .nroResolucion("RES-UBM-BAJA-2026-900")
                .dictamenUbm("Aprobada la baja definitiva por siniestro eléctrico constatado.")
                .tipoBaja(5)
                .build();

        HistorialMovimientoDTO res = movimientoTrazabilidadService.resolverBajaUbm(900, dto);

        assertEquals(MovimientoTrazabilidadServiceImpl.ESTADO_BAJA_PENDIENTE_FIRMA_DIRECTOR, res.getEstadoMovimiento());
        assertEquals(false, activo.getMarcaBaja());
        assertEquals(3, activo.getEstadoLegal());
        assertEquals(5, activo.getTipoBaja());
        assertEquals(5, mov.getTipoBaja());
        assertEquals(5, res.getTipoBaja());
        assertEquals("Siniestro o Caso Fortuito", res.getNombreTipoBaja());
        assertEquals("Pizarra acrílica 2.40m x 1.20m con marco de aluminio", res.getDescripcionActivo());
    }

    @Test
    void testResolverBajaUbm_TipoBajaInexistente_RechazaConIllegalArgumentException() {
        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(61);
        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setIdMovimiento(901);
        mov.setActivoFijo(activo);
        mov.setEstadoMovimiento(3);

        Usuario ubm = new Usuario();
        ubm.setIdUsuario(1);
        ubm.setRol(1);
        ubm.setMarcaBaja(false);

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
        when(historialMovimientoRepository.findById(901)).thenReturn(Optional.of(mov));
        when(conceptoRepository.existsByGrupoIdAndCodigoAndMarcaBajaFalse(17, 999)).thenReturn(false);

        ResolucionBajaUbmDTO dto = ResolucionBajaUbmDTO.builder()
                .idUsuarioUbm(1)
                .aprobado(true)
                .nroResolucion("RES-UBM-901")
                .dictamenUbm("Dictamen con tipo de baja inválido.")
                .tipoBaja(999)
                .build();

        assertThrows(IllegalArgumentException.class, () -> movimientoTrazabilidadService.resolverBajaUbm(901, dto));
    }

    @Test
    void testReportarDano_AmbienteCompartidoConMensajeLargo_GuardaSinError() {
        SieInfraestructura sie = new SieInfraestructura();
        sie.setIdSieInfraestructura(7);
        sie.setNombreEdificio("Infraestructura Educativa Compartida Complejo Escolar Macrodistrito Sur Zona Calacoto Bloque Principal");

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(10);
        ue.setNombreColegio("U.E. Copacabana Turno Mañana");
        ue.setSieInfraestructura(sie);

        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(25);
        amb.setNombreAmbiente("Laboratorio Multidisciplinario de Ciencias Exactas, Física, Química y Robótica Educativa Compartido Planta Alta");
        amb.setTipoUso(2); // Uso Compartido
        amb.setSieInfraestructura(sie);
        amb.setUnidadEducativa(ue);

        CatalogoBien cat = new CatalogoBien();
        cat.setIdCatalogo(2);
        cat.setNombreBien("Estación de Trabajo Computacional y Proyección Interactiva de Alta Resolución para Laboratorios Escolares");

        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(70);
        activo.setCodigoPatrimonial("100000000000070");
        activo.setCatalogoBien(cat);
        activo.setAmbiente(amb);
        activo.setEstadoFisico(1);
        activo.setEsOperativo(true);
        activo.setEstadoLegal(1);
        activo.setMarcaBaja(false);
        activo.setUsuarioCustodio(4);

        Usuario secretaria = new Usuario();
        secretaria.setIdUsuario(5);
        secretaria.setRol(5);
        secretaria.setUnidadEducativa(ue);

        Usuario director = new Usuario();
        director.setIdUsuario(4);
        director.setRol(4);
        director.setUnidadEducativa(ue);

        when(activoFijoRepository.findById(70)).thenReturn(Optional.of(activo));
        when(usuarioRepository.findById(5)).thenReturn(Optional.of(secretaria));
        when(unidadEducativaRepository.findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(7))
                .thenReturn(List.of(ue));
        when(usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, 10))
                .thenReturn(List.of(director));
        when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(inv -> inv.getArgument(0));
        when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(inv -> {
            HistorialMovimiento h = inv.getArgument(0);
            h.setIdMovimiento(701);
            return h;
        });

        ReporteDanoCreateDTO dto = ReporteDanoCreateDTO.builder()
                .idActivo(70)
                .usuarioReporto(5)
                .nuevoEstadoFisico(3)
                .esOperativo(false)
                .observacion("Cortocircuito en fuente de poder observado durante clases.")
                .evidenciaFoto("data:image/png;base64,AAA")
                .build();

        HistorialMovimientoDTO res = movimientoTrazabilidadService.reportarDanoActivo(dto);

        assertNotNull(res);
        assertEquals(701, res.getIdMovimiento());
        ArgumentCaptor<NotificacionCreateDTO> notifCaptor = ArgumentCaptor.forClass(NotificacionCreateDTO.class);
        verify(notificacionService).crearNotificacion(notifCaptor.capture());
        assertTrue(notifCaptor.getValue().getMensajeAlerta().length() > 350);
    }

    @Test
    void testReportarDano_FalloEnNotificacionSecundaria_NoRompeGuardadoDelReporte() {
        SieInfraestructura sie = new SieInfraestructura();
        sie.setIdSieInfraestructura(8);
        sie.setNombreEdificio("Edificio Escolar Central");

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(11);
        ue.setNombreColegio("U.E. Bolivia");
        ue.setSieInfraestructura(sie);

        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(26);
        amb.setNombreAmbiente("Aula Compartida 101");
        amb.setTipoUso(2);
        amb.setSieInfraestructura(sie);
        amb.setUnidadEducativa(ue);

        CatalogoBien cat = new CatalogoBien();
        cat.setIdCatalogo(3);
        cat.setNombreBien("Pizarra Acrílica");

        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(71);
        activo.setCodigoPatrimonial("100000000000071");
        activo.setCatalogoBien(cat);
        activo.setAmbiente(amb);
        activo.setEstadoFisico(1);
        activo.setEsOperativo(true);
        activo.setEstadoLegal(1);
        activo.setMarcaBaja(false);
        activo.setUsuarioCustodio(4);

        Usuario secretaria = new Usuario();
        secretaria.setIdUsuario(5);
        secretaria.setRol(5);
        secretaria.setUnidadEducativa(ue);

        Usuario director = new Usuario();
        director.setIdUsuario(4);
        director.setRol(4);
        director.setUnidadEducativa(ue);

        when(activoFijoRepository.findById(71)).thenReturn(Optional.of(activo));
        when(usuarioRepository.findById(5)).thenReturn(Optional.of(secretaria));
        when(unidadEducativaRepository.findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(8))
                .thenReturn(List.of(ue));
        when(usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, 11))
                .thenReturn(List.of(director));
        when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(inv -> inv.getArgument(0));
        when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(inv -> {
            HistorialMovimiento h = inv.getArgument(0);
            h.setIdMovimiento(702);
            return h;
        });
        doThrow(new DataIntegrityViolationException("Fallo simulado en notificación secundaria"))
                .when(notificacionService).crearNotificacion(any(NotificacionCreateDTO.class));

        ReporteDanoCreateDTO dto = ReporteDanoCreateDTO.builder()
                .idActivo(71)
                .usuarioReporto(5)
                .nuevoEstadoFisico(3)
                .esOperativo(false)
                .observacion("Marco roto y superficie dañada en aula compartida.")
                .evidenciaFoto("data:image/png;base64,BBB")
                .build();

        HistorialMovimientoDTO res = movimientoTrazabilidadService.reportarDanoActivo(dto);

        assertNotNull(res);
        assertEquals(702, res.getIdMovimiento());
        verify(historialMovimientoRepository).save(any(HistorialMovimiento.class));
    }
}
