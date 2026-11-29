package bo.gob.lapaz.geopatedu.inventario.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.DistritoMunicipal;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.Subalcaldia;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.dto.ConteoCategoriaSigDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.ResumenInventarioSigPredioDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.ResumenInventarioSigUeDTO;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.CatalogoBienRepository;
import bo.gob.lapaz.geopatedu.migracion.repository.ActivoHistoricoRepository;
import bo.gob.lapaz.geopatedu.migracion.repository.CodigoAntiguoActivoRepository;
import bo.gob.lapaz.geopatedu.parametros.entity.Concepto;
import bo.gob.lapaz.geopatedu.parametros.repository.ConceptoRepository;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.service.GeneradorPdfService;
import bo.gob.lapaz.geopatedu.trazabilidad.service.GeneradorPdfServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Visor Geográfico SIG — Conteo real por categorías MEFP 2026 y semáforo operativo")
class ResumenInventarioSigServiceTest {

    @Mock
    private CatalogoBienRepository catalogoBienRepository;
    @Mock
    private ActivoFijoRepository activoFijoRepository;
    @Mock
    private AmbienteRepository ambienteRepository;
    @Mock
    private SieInfraestructuraRepository sieInfraestructuraRepository;
    @Mock
    private UnidadEducativaRepository unidadEducativaRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private NotificacionService notificacionService;
    @Mock
    private BitacoraAuditoriaService bitacoraAuditoriaService;
    @Mock
    private ConceptoRepository conceptoRepository;
    @Mock
    private HistorialMovimientoRepository historialMovimientoRepository;
    @Mock
    private RelevoCustodiaRepository relevoCustodiaRepository;
    @Mock
    private GeneradorPdfService generadorPdfService;
    @Mock
    private ActivoHistoricoRepository activoHistoricoRepository;
    @Mock
    private CodigoAntiguoActivoRepository codigoAntiguoActivoRepository;

    @InjectMocks
    private CatalogoActivoServiceImpl service;

    private SieInfraestructura predio;
    private UnidadEducativa ueManana;
    private UnidadEducativa ueTarde;
    private Ambiente ambCompartido;
    private Ambiente ambExclusivoManana;
    private Ambiente ambExclusivoTarde;
    private CatalogoBien catPupitre;
    private CatalogoBien catSilla;
    private CatalogoBien catComputadora;
    private CatalogoBien catBalon;

    @BeforeEach
    void setUp() {
        Subalcaldia sub = new Subalcaldia();
        sub.setNombreSubalcaldia("Subalcaldía Centro");
        DistritoMunicipal dist = new DistritoMunicipal();
        dist.setNumeroDistrito(1);
        dist.setSubalcaldia(sub);

        predio = new SieInfraestructura();
        predio.setIdSieInfraestructura(1);
        predio.setCodigoSieInfraestructura("80730001");
        predio.setNombreEdificio("Módulo Copacabana");
        predio.setDistritoMunicipal(dist);
        predio.setMarcaBaja(false);

        ueManana = new UnidadEducativa();
        ueManana.setIdUe(10);
        ueManana.setCodigoSieAcademico("80731010");
        ueManana.setNombreColegio("U.E. Copacabana Mañana");
        ueManana.setTurno(1);
        ueManana.setNivelEducativo(2);
        ueManana.setCantidadEstudiantes(50);
        ueManana.setSieInfraestructura(predio);
        ueManana.setMarcaBaja(false);

        ueTarde = new UnidadEducativa();
        ueTarde.setIdUe(20);
        ueTarde.setCodigoSieAcademico("80731020");
        ueTarde.setNombreColegio("U.E. Copacabana Tarde");
        ueTarde.setTurno(2);
        ueTarde.setNivelEducativo(3);
        ueTarde.setCantidadEstudiantes(80);
        ueTarde.setSieInfraestructura(predio);
        ueTarde.setMarcaBaja(false);

        ambCompartido = new Ambiente();
        ambCompartido.setIdAmbiente(100);
        ambCompartido.setTipoUso(2);
        ambCompartido.setSieInfraestructura(predio);

        ambExclusivoManana = new Ambiente();
        ambExclusivoManana.setIdAmbiente(101);
        ambExclusivoManana.setTipoUso(1);
        ambExclusivoManana.setSieInfraestructura(predio);
        ambExclusivoManana.setUnidadEducativa(ueManana);

        ambExclusivoTarde = new Ambiente();
        ambExclusivoTarde.setIdAmbiente(102);
        ambExclusivoTarde.setTipoUso(1);
        ambExclusivoTarde.setSieInfraestructura(predio);
        ambExclusivoTarde.setUnidadEducativa(ueTarde);

        catPupitre = crearCatalogo(1, "43110", "Pupitre Unipersonal Metálico", 1);
        catSilla = crearCatalogo(2, "43120", "Silla Escolar Ergonómica", 1);
        catComputadora = crearCatalogo(3, "43121", "Computadora de Escritorio", 2);
        catBalon = crearCatalogo(4, "45210", "Set de Balones Deportivos", 5);
    }

    private CatalogoBien crearCatalogo(Integer id, String cod, String nombre, Integer cat) {
        CatalogoBien c = new CatalogoBien();
        c.setIdCatalogo(id);
        c.setCodigoClasificador(cod);
        c.setNombreBien(nombre);
        c.setCategoria(cat);
        return c;
    }

    private ActivoFijo crearActivo(Integer id, CatalogoBien cb, Ambiente amb, boolean operativo, int estadoFisico, int estadoLegal, boolean baja) {
        ActivoFijo a = new ActivoFijo();
        a.setIdActivo(id);
        a.setCatalogoBien(cb);
        a.setAmbiente(amb);
        a.setEsOperativo(operativo);
        a.setEstadoFisico(estadoFisico);
        a.setEstadoLegal(estadoLegal);
        a.setMarcaBaja(baja);
        return a;
    }

    private Concepto crearConceptoCat(int codigo, String desc) {
        Concepto c = new Concepto();
        c.setGrupoId(6);
        c.setCodigo(codigo);
        c.setDescripcion(desc);
        c.setMarcaBaja(false);
        return c;
    }

    @Test
    @DisplayName("Calcula conteo real por Predio y por U.E. (compartidos + exclusivos propios), excluye bajas y separa Pupitres vs Sillas")
    void obtenerResumenInventarioSigPredio_discriminaPorUeYAgrupaCategoriasMefp() {
        List<ActivoFijo> activos = List.of(
                // 5 compartidos (3 pupitres + 2 sillas operativos)
                crearActivo(1, catPupitre, ambCompartido, true, 1, 1, false),
                crearActivo(2, catPupitre, ambCompartido, true, 1, 1, false),
                crearActivo(3, catPupitre, ambCompartido, true, 1, 1, false),
                crearActivo(4, catSilla, ambCompartido, true, 1, 1, false),
                crearActivo(5, catSilla, ambCompartido, true, 1, 1, false),
                // 3 exclusivos UE Mañana (2 computadoras operativas + 1 silla fuera de uso)
                crearActivo(6, catComputadora, ambExclusivoManana, true, 1, 1, false),
                crearActivo(7, catComputadora, ambExclusivoManana, true, 2, 1, false),
                crearActivo(8, catSilla, ambExclusivoManana, false, 3, 1, false),
                // 4 exclusivos UE Tarde (4 balones operativos)
                crearActivo(9, catBalon, ambExclusivoTarde, true, 1, 1, false),
                crearActivo(10, catBalon, ambExclusivoTarde, true, 1, 1, false),
                crearActivo(11, catBalon, ambExclusivoTarde, true, 1, 1, false),
                crearActivo(12, catBalon, ambExclusivoTarde, true, 1, 1, false),
                // 1 dado de baja definitiva (estadoLegal=4) -> DEBE EXCLUIRSE
                crearActivo(13, catPupitre, ambExclusivoManana, false, 4, 4, false)
        );

        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(predio));
        when(unidadEducativaRepository.findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(1))
                .thenReturn(List.of(ueManana, ueTarde));
        when(activoFijoRepository.findByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalse(1))
                .thenReturn(activos);
        when(conceptoRepository.findByGrupoIdAndMarcaBajaFalseOrderByCodigoAsc(6)).thenReturn(List.of(
                crearConceptoCat(1, "Mobiliario Escolar y de Oficina"),
                crearConceptoCat(2, "Equipo de Computación"),
                crearConceptoCat(5, "Equipamiento Deportivo")
        ));

        ResumenInventarioSigPredioDTO res = service.obtenerResumenInventarioSigPredio(1);

        // Consolidado del predio (12 vigentes, NO duplica compartidos, excluye el dado de baja)
        assertEquals(12, res.getTotalActivosVigentes());
        assertEquals(11, res.getTotalOperativos());
        assertEquals(1, res.getTotalFueraDeUso());
        assertEquals(91.7, res.getPorcentajeOperatividad());
        assertEquals("OPTIMO", res.getEstadoOperativoSemaforo());
        assertEquals(5, res.getTotalCompartidos());
        assertEquals(7, res.getTotalExclusivos());

        // UE Mañana (id=10): 5 compartidos + 3 exclusivos = 8 (NO incluye los 4 balones de UE Tarde)
        ResumenInventarioSigUeDTO resManana = res.getUnidadesEducativas().stream()
                .filter(u -> u.getIdUe().equals(10)).findFirst().orElseThrow();
        assertEquals(8, resManana.getTotalActivosVigentes());
        assertEquals(7, resManana.getTotalOperativos());
        assertEquals(1, resManana.getTotalFueraDeUso());
        assertEquals(87.5, resManana.getPorcentajeOperatividad());
        assertEquals("OPTIMO", resManana.getEstadoOperativoSemaforo());
        assertEquals(50, resManana.getMatriculaEstudiantes());

        // Categorías de UE Mañana: Mobiliario (6) y Equipo de Computación (2)
        assertEquals(2, resManana.getConteoPorCategoria().size());
        ConteoCategoriaSigDTO catMob = resManana.getConteoPorCategoria().get(0);
        assertEquals("Mobiliario Escolar y de Oficina", catMob.getNombreCategoria());
        assertEquals(6, catMob.getTotalActivos());
        assertEquals(2, catMob.getDetalleBienes().size());
        assertTrue(catMob.getDetalleBienes().stream()
                .anyMatch(b -> b.getNombreBien().equals("Pupitre Unipersonal Metálico") && b.getCantidad() == 3));
        assertTrue(catMob.getDetalleBienes().stream()
                .anyMatch(b -> b.getNombreBien().equals("Silla Escolar Ergonómica") && b.getCantidad() == 3 && b.getOperativos() == 2));

        // UE Tarde (id=20): 5 compartidos + 4 exclusivos = 9 (100% operativo)
        ResumenInventarioSigUeDTO resTarde = res.getUnidadesEducativas().stream()
                .filter(u -> u.getIdUe().equals(20)).findFirst().orElseThrow();
        assertEquals(9, resTarde.getTotalActivosVigentes());
        assertEquals(9, resTarde.getTotalOperativos());
        assertEquals(100.0, resTarde.getPorcentajeOperatividad());
        assertEquals("OPTIMO", resTarde.getEstadoOperativoSemaforo());

        // Verificar generación de PDF técnico SIG sin texto de déficit ficticio
        GeneradorPdfServiceImpl pdfService = new GeneradorPdfServiceImpl();
        byte[] pdfBytes = pdfService.generarPdfReporteInfraestructuraSig(res, 10);
        assertNotNull(pdfBytes);
        assertTrue(pdfBytes.length > 500);
        assertTrue(new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII).startsWith("%PDF-"));
    }

    @Test
    @DisplayName("Semáforo clasifica correctamente OPTIMO (>=85%), ATENCION (60–84%) y CRITICO (<60% o 0 activos)")
    void obtenerResumenInventarioSigPredio_clasificaSemaforoCorrectamente() {
        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(predio));
        when(unidadEducativaRepository.findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(1))
                .thenReturn(List.of(ueManana));
        when(conceptoRepository.findByGrupoIdAndMarcaBajaFalseOrderByCodigoAsc(6)).thenReturn(List.of());

        // Caso 1: 0 activos -> CRITICO
        when(activoFijoRepository.findByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalse(1))
                .thenReturn(List.of());
        ResumenInventarioSigPredioDTO vacio = service.obtenerResumenInventarioSigPredio(1);
        assertEquals("CRITICO", vacio.getEstadoOperativoSemaforo());
        assertEquals(0.0, vacio.getPorcentajeOperatividad());

        // Caso 2: 7 de 10 operativos (70%) -> ATENCION
        List<ActivoFijo> diezActivos = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            diezActivos.add(crearActivo(i, catPupitre, ambCompartido, i <= 7, i <= 7 ? 1 : 3, 1, false));
        }
        when(activoFijoRepository.findByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalse(1))
                .thenReturn(diezActivos);
        ResumenInventarioSigPredioDTO atencion = service.obtenerResumenInventarioSigPredio(1);
        assertEquals("ATENCION", atencion.getEstadoOperativoSemaforo());
        assertEquals(70.0, atencion.getPorcentajeOperatividad());

        // Caso 3: 2 de 5 operativos (40%) -> CRITICO
        List<ActivoFijo> cincoActivos = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            cincoActivos.add(crearActivo(i, catPupitre, ambCompartido, i <= 2, i <= 2 ? 1 : 4, 1, false));
        }
        when(activoFijoRepository.findByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalse(1))
                .thenReturn(cincoActivos);
        ResumenInventarioSigPredioDTO critico = service.obtenerResumenInventarioSigPredio(1);
        assertEquals("CRITICO", critico.getEstadoOperativoSemaforo());
        assertEquals(40.0, critico.getPorcentajeOperatividad());
    }
}
