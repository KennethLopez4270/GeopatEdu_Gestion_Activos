package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.dto.ActivoFijoDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.GestionAulaDTO;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.service.CatalogoActivoServiceImpl;
import bo.gob.lapaz.geopatedu.parametros.entity.Concepto;
import bo.gob.lapaz.geopatedu.parametros.repository.ConceptoRepository;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.HistorialMovimientoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionBajaUbmDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.EvidenciaDigitalRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BajasTipoBajaRegresionTest {

    @Mock private ActivoFijoRepository activoFijoRepository;
    @Mock private AmbienteRepository ambienteRepository;
    @Mock private UnidadEducativaRepository unidadEducativaRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private HistorialMovimientoRepository historialMovimientoRepository;
    @Mock private EvidenciaDigitalRepository evidenciaDigitalRepository;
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

        when(historialMovimientoRepository.findById(900)).thenReturn(Optional.of(mov));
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

        assertTrue(activo.getMarcaBaja());
        assertEquals(4, activo.getEstadoLegal());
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
}
