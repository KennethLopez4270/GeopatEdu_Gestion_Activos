package bo.gob.lapaz.geopatedu.migracion.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.CatalogoBienRepository;
import bo.gob.lapaz.geopatedu.inventario.service.ResolutorCustodioService;
import bo.gob.lapaz.geopatedu.migracion.dto.ActivoHistoricoDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.CodigoAntiguoDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.HomologacionItemDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.ItemHistoricoCreateDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.LoteHistoricoCreateDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.RegistroHistoricoActivoDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.ResumenCargaHistoricaDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.VinculacionHistoricaCreateDTO;
import bo.gob.lapaz.geopatedu.migracion.entity.ActivoHistorico;
import bo.gob.lapaz.geopatedu.migracion.entity.CodigoAntiguoActivo;
import bo.gob.lapaz.geopatedu.migracion.entity.RegistroHistoricoActivo;
import bo.gob.lapaz.geopatedu.migracion.entity.RegistroHistoricoCustodio;
import bo.gob.lapaz.geopatedu.migracion.repository.ActivoHistoricoRepository;
import bo.gob.lapaz.geopatedu.migracion.repository.CodigoAntiguoActivoRepository;
import bo.gob.lapaz.geopatedu.migracion.repository.RegistroHistoricoActivoRepository;
import bo.gob.lapaz.geopatedu.migracion.repository.RegistroHistoricoCustodioRepository;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MigracionHistoricaServiceTest {

    @Mock
    private RegistroHistoricoCustodioRepository registroHistoricoCustodioRepository;

    @Mock
    private RegistroHistoricoActivoRepository registroHistoricoActivoRepository;

    @Mock
    private CodigoAntiguoActivoRepository codigoAntiguoActivoRepository;

    @Mock
    private ActivoHistoricoRepository activoHistoricoRepository;

    @Mock
    private ActivoFijoRepository activoFijoRepository;

    @Mock
    private BitacoraAuditoriaService bitacoraAuditoriaService;

    @Mock
    private CatalogoBienRepository catalogoBienRepository;

    @Mock
    private AmbienteRepository ambienteRepository;

    @Mock
    private NotificacionService notificacionService;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ResolutorCustodioService resolutorCustodioService;

    @Mock
    private UnidadEducativaRepository unidadEducativaRepository;

    @Mock
    private RelevoCustodiaRepository relevoCustodiaRepository;

    @Mock
    private HistorialMovimientoRepository historialMovimientoRepository;

    @InjectMocks
    private MigracionHistoricaServiceImpl migracionHistoricaService;

    @Test
    void testProcesarLoteHistorico_Success() {
        CodigoAntiguoDTO cod = CodigoAntiguoDTO.builder()
                .tipoCodigo(901)
                .valorCodigo("GAMLP-001")
                .build();

        ItemHistoricoCreateDTO item = ItemHistoricoCreateDTO.builder()
                .descripcionOriginal("Mesa de roble")
                .estadoOriginal("Bueno")
                .dotacionOriginal("2015")
                .ubicacionOriginal("Aula 1")
                .codigosAntiguos(List.of(cod))
                .build();

        LoteHistoricoCreateDTO lote = LoteHistoricoCreateDTO.builder()
                .usuarioRegistro(1)
                .macrodistrito("Cotahuma")
                .codigoSie("80730001")
                .centroEducativo("Colegio Bolivar")
                .turno("Mañana")
                .nombreDirector("Juan Perez")
                .ciDirector("1234567")
                .fechaDocumentoOriginal(LocalDateTime.now())
                .activos(List.of(item))
                .build();

        when(registroHistoricoCustodioRepository.save(any(RegistroHistoricoCustodio.class))).thenAnswer(i -> {
            RegistroHistoricoCustodio c = i.getArgument(0);
            c.setIdHistoricoCustodio(1);
            return c;
        });

        when(codigoAntiguoActivoRepository.existsByTipoCodigoAndValorCodigoIgnoreCase(901, "GAMLP-001")).thenReturn(false);

        when(registroHistoricoActivoRepository.save(any(RegistroHistoricoActivo.class))).thenAnswer(i -> {
            RegistroHistoricoActivo a = i.getArgument(0);
            a.setIdHistoricoActivo(10);
            return a;
        });

        ResumenCargaHistoricaDTO resumen = migracionHistoricaService.procesarLoteHistorico(lote);

        assertNotNull(resumen);
        assertEquals(1, resumen.getTotalRecibidos());
        assertEquals(1, resumen.getTotalInsertados());
        assertEquals(0, resumen.getTotalDescartadosPorAnomalia());
        verify(bitacoraAuditoriaService).registrarEvento(any(BitacoraCreateDTO.class));
    }

    @Test
    void testProcesarLoteHistorico_DiscardEmptyDescriptionAndDuplicateCode() {
        // Ítem 1: Válido
        CodigoAntiguoDTO cod1 = CodigoAntiguoDTO.builder()
                .tipoCodigo(901)
                .valorCodigo("GAMLP-100")
                .build();
        ItemHistoricoCreateDTO itemValido = ItemHistoricoCreateDTO.builder()
                .descripcionOriginal("Silla metálica")
                .codigosAntiguos(List.of(cod1))
                .build();

        // Ítem 2: Descripción vacía -> debe descartarse
        ItemHistoricoCreateDTO itemVacio = ItemHistoricoCreateDTO.builder()
                .descripcionOriginal("   ")
                .build();

        // Ítem 3: Código duplicado ya existente en BD -> debe descartarse
        CodigoAntiguoDTO codDuplicado = CodigoAntiguoDTO.builder()
                .tipoCodigo(901)
                .valorCodigo("GAMLP-DUPLICADO")
                .build();
        ItemHistoricoCreateDTO itemCodDuplicado = ItemHistoricoCreateDTO.builder()
                .descripcionOriginal("Escritorio")
                .codigosAntiguos(List.of(codDuplicado))
                .build();

        // Ítem 4: Nulo -> debe descartarse
        ItemHistoricoCreateDTO itemNulo = null;

        List<ItemHistoricoCreateDTO> activos = new ArrayList<>();
        activos.add(itemValido);
        activos.add(itemVacio);
        activos.add(itemCodDuplicado);
        activos.add(itemNulo);

        LoteHistoricoCreateDTO lote = LoteHistoricoCreateDTO.builder()
                .usuarioRegistro(1)
                .macrodistrito("Centro")
                .codigoSie("80730002")
                .centroEducativo("Colegio Sucre")
                .turno("Tarde")
                .nombreDirector("Maria Lopez")
                .ciDirector("7654321")
                .fechaDocumentoOriginal(LocalDateTime.now())
                .activos(activos)
                .build();

        when(registroHistoricoCustodioRepository.save(any(RegistroHistoricoCustodio.class))).thenAnswer(i -> {
            RegistroHistoricoCustodio c = i.getArgument(0);
            c.setIdHistoricoCustodio(2);
            return c;
        });

        when(codigoAntiguoActivoRepository.existsByTipoCodigoAndValorCodigoIgnoreCase(901, "GAMLP-100")).thenReturn(false);
        when(codigoAntiguoActivoRepository.existsByTipoCodigoAndValorCodigoIgnoreCase(901, "GAMLP-DUPLICADO")).thenReturn(true);

        when(registroHistoricoActivoRepository.save(any(RegistroHistoricoActivo.class))).thenAnswer(i -> {
            RegistroHistoricoActivo a = i.getArgument(0);
            a.setIdHistoricoActivo(20);
            return a;
        });

        ResumenCargaHistoricaDTO resumen = migracionHistoricaService.procesarLoteHistorico(lote);

        assertNotNull(resumen);
        assertEquals(4, resumen.getTotalRecibidos());
        assertEquals(1, resumen.getTotalInsertados());
        assertEquals(3, resumen.getTotalDescartadosPorAnomalia()); // Vacio, Duplicado, Nulo
    }

    @Test
    void testProcesarLoteHistorico_DiscardDuplicateCodeInSameBatch() {
        CodigoAntiguoDTO codA = CodigoAntiguoDTO.builder().tipoCodigo(901).valorCodigo("REPETIDO").build();
        ItemHistoricoCreateDTO itemA = ItemHistoricoCreateDTO.builder().descripcionOriginal("Bien A").codigosAntiguos(List.of(codA)).build();

        CodigoAntiguoDTO codB = CodigoAntiguoDTO.builder().tipoCodigo(901).valorCodigo("REPETIDO").build();
        ItemHistoricoCreateDTO itemB = ItemHistoricoCreateDTO.builder().descripcionOriginal("Bien B").codigosAntiguos(List.of(codB)).build();

        LoteHistoricoCreateDTO lote = LoteHistoricoCreateDTO.builder()
                .usuarioRegistro(1)
                .macrodistrito("Sur")
                .codigoSie("80730003")
                .centroEducativo("Colegio Sur")
                .turno("Mañana")
                .nombreDirector("Pedro Gómez")
                .ciDirector("9876543")
                .fechaDocumentoOriginal(LocalDateTime.now())
                .activos(List.of(itemA, itemB))
                .build();

        when(registroHistoricoCustodioRepository.save(any(RegistroHistoricoCustodio.class))).thenAnswer(i -> i.getArgument(0));
        when(codigoAntiguoActivoRepository.existsByTipoCodigoAndValorCodigoIgnoreCase(eq(901), eq("REPETIDO"))).thenReturn(false);
        when(registroHistoricoActivoRepository.save(any(RegistroHistoricoActivo.class))).thenAnswer(i -> i.getArgument(0));

        ResumenCargaHistoricaDTO resumen = migracionHistoricaService.procesarLoteHistorico(lote);

        assertEquals(2, resumen.getTotalRecibidos());
        assertEquals(1, resumen.getTotalInsertados());
        assertEquals(1, resumen.getTotalDescartadosPorAnomalia()); // itemB descartado por estar repetido en el mismo lote
    }

    @Test
    void testVincularConActivoOficial_Success() {
        RegistroHistoricoActivo historico = new RegistroHistoricoActivo();
        historico.setIdHistoricoActivo(10);
        historico.setDescripcionOriginal("Pupitre antiguo");

        ActivoFijo oficial = new ActivoFijo();
        oficial.setIdActivo(50);
        oficial.setCodigoPatrimonial("PAT-2026-00050");

        when(registroHistoricoActivoRepository.findById(10)).thenReturn(Optional.of(historico));
        when(activoFijoRepository.findById(50)).thenReturn(Optional.of(oficial));
        when(activoHistoricoRepository.existsByRegistroHistoricoActivo_IdHistoricoActivo(10)).thenReturn(false);
        when(activoHistoricoRepository.save(any(ActivoHistorico.class))).thenAnswer(i -> {
            ActivoHistorico ah = i.getArgument(0);
            ah.setIdActivoHistorico(100);
            return ah;
        });

        VinculacionHistoricaCreateDTO dto = VinculacionHistoricaCreateDTO.builder()
                .idHistoricoActivo(10)
                .idActivo(50)
                .usuarioEjecutor(1)
                .build();

        ActivoHistoricoDTO res = migracionHistoricaService.vincularConActivoOficial(dto);

        assertNotNull(res);
        assertEquals(100, res.getIdActivoHistorico());
        assertEquals(10, res.getIdHistoricoActivo());
        assertEquals("PAT-2026-00050", res.getCodigoPatrimonial());
        verify(bitacoraAuditoriaService).registrarEvento(any(BitacoraCreateDTO.class));
    }

    @Test
    void testVincularConActivoOficial_AlreadyLinked_ThrowsException() {
        RegistroHistoricoActivo historico = new RegistroHistoricoActivo();
        historico.setIdHistoricoActivo(10);

        ActivoFijo oficial = new ActivoFijo();
        oficial.setIdActivo(50);

        when(registroHistoricoActivoRepository.findById(10)).thenReturn(Optional.of(historico));
        when(activoFijoRepository.findById(50)).thenReturn(Optional.of(oficial));
        when(activoHistoricoRepository.existsByRegistroHistoricoActivo_IdHistoricoActivo(10)).thenReturn(true);

        VinculacionHistoricaCreateDTO dto = VinculacionHistoricaCreateDTO.builder()
                .idHistoricoActivo(10)
                .idActivo(50)
                .usuarioEjecutor(1)
                .build();

        assertThrows(IllegalArgumentException.class, () -> migracionHistoricaService.vincularConActivoOficial(dto));
    }

    @Test
    void testBuscarPorCodigoAntiguo() {
        RegistroHistoricoActivo historico = new RegistroHistoricoActivo();
        historico.setIdHistoricoActivo(1);
        historico.setDescripcionOriginal("Mesa");

        CodigoAntiguoActivo cod = new CodigoAntiguoActivo();
        cod.setIdCodigoAntiguo(1);
        cod.setValorCodigo("GAMLP-123");
        cod.setRegistroHistoricoActivo(historico);

        when(codigoAntiguoActivoRepository.findByValorCodigoContainingIgnoreCase("GAMLP-123")).thenReturn(List.of(cod));
        when(codigoAntiguoActivoRepository.findByRegistroHistoricoActivo_IdHistoricoActivo(1)).thenReturn(List.of(cod));
        when(activoHistoricoRepository.findByRegistroHistoricoActivo_IdHistoricoActivo(1)).thenReturn(Optional.empty());

        List<RegistroHistoricoActivoDTO> list = migracionHistoricaService.buscarPorCodigoAntiguo("GAMLP-123");

        assertEquals(1, list.size());
        assertEquals("Mesa", list.get(0).getDescripcionOriginal());
    }

    @Test
    void testListarPorLoteCustodio() {
        RegistroHistoricoActivo historico = new RegistroHistoricoActivo();
        historico.setIdHistoricoActivo(1);
        historico.setDescripcionOriginal("Armario");

        when(registroHistoricoActivoRepository.findByRegistroHistoricoCustodio_IdHistoricoCustodio(5))
                .thenReturn(List.of(historico));
        when(codigoAntiguoActivoRepository.findByRegistroHistoricoActivo_IdHistoricoActivo(1)).thenReturn(List.of());
        when(activoHistoricoRepository.findByRegistroHistoricoActivo_IdHistoricoActivo(1)).thenReturn(Optional.empty());

        List<RegistroHistoricoActivoDTO> list = migracionHistoricaService.listarPorLoteCustodio(5);

        assertEquals(1, list.size());
        assertEquals("Armario", list.get(0).getDescripcionOriginal());
    }

    @Test
    void testListarLotesPorCodigoSie() {
        RegistroHistoricoCustodio custodio = new RegistroHistoricoCustodio();
        custodio.setIdHistoricoCustodio(1);
        custodio.setCodigoSie("80730001");
        custodio.setCentroEducativo("Colegio Bolivar");
        custodio.setFechaCargaSistema(LocalDateTime.now());

        when(registroHistoricoCustodioRepository.findByCodigoSieOrderByFechaCargaSistemaDesc("80730001"))
                .thenReturn(List.of(custodio));
        when(registroHistoricoActivoRepository.findByRegistroHistoricoCustodio_IdHistoricoCustodio(1))
                .thenReturn(List.of(new RegistroHistoricoActivo()));

        List<ResumenCargaHistoricaDTO> list = migracionHistoricaService.listarLotesPorCodigoSie("80730001");

        assertEquals(1, list.size());
        assertEquals("80730001", list.get(0).getCodigoSie());
        assertEquals(1, list.get(0).getTotalInsertados());
    }

    @Test
    void testHomologarItemHistorico_AmbienteCompartido_AsignaCustodioDirectorResponsable() {
        Ambiente ambCompartido = new Ambiente();
        ambCompartido.setIdAmbiente(10);
        ambCompartido.setTipoUso(2); // Compartido

        CatalogoBien cat = new CatalogoBien();
        cat.setIdCatalogo(2);
        cat.setCodigoClasificador("43110");
        cat.setNombreBien("Pupitre Unipersonal Escolar");

        RegistroHistoricoActivo regActivo = new RegistroHistoricoActivo();
        regActivo.setIdHistoricoActivo(100);
        regActivo.setDescripcionOriginal("Pupitre Histórico");

        HomologacionItemDTO dto = HomologacionItemDTO.builder()
                .idHistoricoActivo(100)
                .idCatalogo(2)
                .idAmbiente(10)
                .usuarioCustodio(99) // Custodio temporal o fallback
                .usuarioEjecutor(1)
                .codigoPatrimonial("HIST-001")
                .estadoFisico(1)
                .build();

        when(registroHistoricoActivoRepository.findById(100)).thenReturn(Optional.of(regActivo));
        when(catalogoBienRepository.findById(2)).thenReturn(Optional.of(cat));
        when(ambienteRepository.findById(10)).thenReturn(Optional.of(ambCompartido));
        when(resolutorCustodioService.resolverCustodioPorAmbiente(ambCompartido, 99)).thenReturn(8); // Director de UE responsable
        when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> {
            ActivoFijo a = i.getArgument(0);
            a.setIdActivo(1);
            return a;
        });
        when(activoHistoricoRepository.save(any(ActivoHistorico.class))).thenAnswer(i -> {
            ActivoHistorico ah = i.getArgument(0);
            ah.setIdActivoHistorico(1);
            return ah;
        });

        ActivoHistoricoDTO res = migracionHistoricaService.homologarItemHistorico(dto);

        assertNotNull(res);
        verify(activoFijoRepository).save(org.mockito.ArgumentMatchers.argThat(a ->
                Integer.valueOf(8).equals(a.getUsuarioCustodio()) &&
                a.getAmbiente().equals(ambCompartido)
        ));
    }

    @Test
    void testDarVistoBuenoUbmLote_AmbienteCompartido_AsignaCustodioDirectorResponsable() {
        SieInfraestructura sie = new SieInfraestructura();
        sie.setIdSieInfraestructura(1);

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(1);
        ue.setCodigoSieAcademico("80730001");
        ue.setNombreColegio("Colegio Copacabana");
        ue.setSieInfraestructura(sie);
        ue.setUsuarioDirectorTitularActual(4);
        ue.setMarcaBaja(false);

        Usuario dirTitular = new Usuario();
        dirTitular.setIdUsuario(4);
        dirTitular.setRol(4);
        dirTitular.setMarcaBaja(false);

        Ambiente ambCompartido = new Ambiente();
        ambCompartido.setIdAmbiente(10);
        ambCompartido.setNombreAmbiente("Aula Multiuso 101");
        ambCompartido.setTipoUso(2); // Compartido
        ambCompartido.setSieInfraestructura(sie);

        CatalogoBien cat = new CatalogoBien();
        cat.setIdCatalogo(1);
        cat.setCodigoClasificador("43110");
        cat.setNombreBien("Pupitre Unipersonal Escolar");

        RegistroHistoricoCustodio lote = new RegistroHistoricoCustodio();
        lote.setIdHistoricoCustodio(5);
        lote.setCodigoSie("80730001");
        lote.setCentroEducativo("Colegio Copacabana");
        lote.setCiDirector("1234567");

        RegistroHistoricoActivo reg1 = new RegistroHistoricoActivo();
        reg1.setIdHistoricoActivo(501);
        reg1.setDescripcionOriginal("Mesa histórica");
        reg1.setUbicacionOriginal("Aula Multiuso 101");

        when(registroHistoricoCustodioRepository.findById(5)).thenReturn(Optional.of(lote));
        when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730001"))
                .thenReturn(Optional.of(ue));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirTitular));
        when(ambienteRepository.findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByNombreAmbienteAsc(1))
                .thenReturn(List.of(ambCompartido));
        when(registroHistoricoActivoRepository.findByRegistroHistoricoCustodio_IdHistoricoCustodio(5))
                .thenReturn(List.of(reg1));
        when(catalogoBienRepository.findByMarcaBajaFalseOrderByNombreBienAsc()).thenReturn(List.of(cat));
        when(resolutorCustodioService.resolverCustodioPorAmbiente(eq(ambCompartido), eq(4))).thenReturn(8); // Director responsable
        when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
        when(registroHistoricoCustodioRepository.save(any(RegistroHistoricoCustodio.class))).thenAnswer(i -> i.getArgument(0));

        ResumenCargaHistoricaDTO res = migracionHistoricaService.darVistoBuenoUbmLote(5, 1);

        assertNotNull(res);
        verify(activoFijoRepository, org.mockito.Mockito.atLeastOnce()).save(org.mockito.ArgumentMatchers.argThat(a ->
                Integer.valueOf(8).equals(a.getUsuarioCustodio())
        ));
    }
}

