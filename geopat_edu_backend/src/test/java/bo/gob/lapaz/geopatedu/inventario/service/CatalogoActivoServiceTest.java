package bo.gob.lapaz.geopatedu.inventario.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.dto.ActivoFijoCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.ActivoFijoDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.CatalogoBienCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.CatalogoBienDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DeficitMobiliarioDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DenunciaPublicaCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.GestionAulaDTO;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.CatalogoBienRepository;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.entity.Concepto;
import bo.gob.lapaz.geopatedu.parametros.repository.ConceptoRepository;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.inventario.dto.CustodioReporteDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.ReporteAsignacionesFuncionarioDTO;
import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudDotacion;
import bo.gob.lapaz.geopatedu.migracion.entity.ActivoHistorico;
import bo.gob.lapaz.geopatedu.migracion.entity.CodigoAntiguoActivo;
import bo.gob.lapaz.geopatedu.migracion.entity.RegistroHistoricoActivo;
import bo.gob.lapaz.geopatedu.migracion.entity.RegistroHistoricoCustodio;
import bo.gob.lapaz.geopatedu.migracion.repository.ActivoHistoricoRepository;
import bo.gob.lapaz.geopatedu.migracion.repository.CodigoAntiguoActivoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.service.GeneradorPdfService;
import java.time.LocalDateTime;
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
class CatalogoActivoServiceTest {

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
        private HistorialMovimientoRepository historialMovimientoRepository;

        @Mock
        private BitacoraAuditoriaService bitacoraAuditoriaService;

        @Mock
        private NotificacionService notificacionService;

        @Mock
        private RelevoCustodiaRepository relevoCustodiaRepository;

        @Mock
        private ResolutorCustodioService resolutorCustodioService;

        @Mock
        private ConceptoRepository conceptoRepository;

        @Mock
        private GeneradorPdfService generadorPdfService;

        @Mock
        private ActivoHistoricoRepository activoHistoricoRepository;

        @Mock
        private CodigoAntiguoActivoRepository codigoAntiguoActivoRepository;

        @InjectMocks
        private CatalogoActivoServiceImpl catalogoActivoService;

        @Test
        void testRegistrarItemCatalogo() {
                Usuario adminUbm = new Usuario();
                adminUbm.setIdUsuario(1);
                adminUbm.setRol(1);
                adminUbm.setMarcaBaja(false);

                CatalogoBienCreateDTO dto = CatalogoBienCreateDTO.builder()
                                .codigoClasificador("43110")
                                .nombreBien("Pupitre Unipersonal")
                                .categoria(1)
                                .nivelRecomendado(1)
                                .descripcion("Pupitre escolar estándar")
                                .usuarioCreacion(1)
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                when(catalogoBienRepository.save(any(CatalogoBien.class))).thenAnswer(invocation -> {
                        CatalogoBien b = invocation.getArgument(0);
                        b.setIdCatalogo(10);
                        return b;
                });

                CatalogoBienDTO res = catalogoActivoService.registrarItemCatalogo(dto);

                assertNotNull(res);
                assertEquals(10, res.getIdCatalogo());
                assertEquals("Pupitre Unipersonal", res.getNombreBien());
                verify(catalogoBienRepository).save(any(CatalogoBien.class));
        }

        @Test
        void testListarCatalogoActivo() {
                CatalogoBien bien = new CatalogoBien();
                bien.setIdCatalogo(1);
                bien.setNombreBien("Silla Escolar");

                when(catalogoBienRepository.findByMarcaBajaFalseOrderByNombreBienAsc()).thenReturn(List.of(bien));

                List<CatalogoBienDTO> list = catalogoActivoService.listarCatalogoActivo();
                assertEquals(1, list.size());
                assertEquals("Silla Escolar", list.get(0).getNombreBien());
        }

        @Test
        void testRegistrarActivoIndividual_Success() {
                ActivoFijoCreateDTO dto = ActivoFijoCreateDTO.builder()
                                .codigoPatrimonial("PAT-2026-00001")
                                .origenAdquisicion(1)
                                .estadoFisico(1)
                                .usuarioCustodio(10)
                                .estadoLegal(1)
                                .idAmbiente(1)
                                .idCatalogo(2)
                                .usuarioCreacion(1)
                                .build();

                Ambiente amb = new Ambiente();
                amb.setIdAmbiente(1);
                amb.setNombreAmbiente("Aula 101");

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(2);
                cat.setNombreBien("Pupitre");

                when(activoFijoRepository.existsByCodigoPatrimonial("PAT-2026-00001")).thenReturn(false);
                when(ambienteRepository.findById(1)).thenReturn(Optional.of(amb));
                when(catalogoBienRepository.findById(2)).thenReturn(Optional.of(cat));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(invocation -> {
                        ActivoFijo a = invocation.getArgument(0);
                        a.setIdActivo(100);
                        return a;
                });

                ActivoFijoDTO res = catalogoActivoService.registrarActivoIndividual(dto);

                assertNotNull(res);
                assertEquals(100, res.getIdActivo());
                assertEquals("PAT-2026-00001", res.getCodigoPatrimonial());
                verify(activoFijoRepository).save(any(ActivoFijo.class));
        }

        @Test
        void testRegistrarActivoIndividual_Duplicate_ThrowsException() {
                ActivoFijoCreateDTO dto = ActivoFijoCreateDTO.builder()
                                .codigoPatrimonial("PAT-2026-00001")
                                .build();

                when(activoFijoRepository.existsByCodigoPatrimonial("PAT-2026-00001")).thenReturn(true);

                assertThrows(IllegalArgumentException.class,
                                () -> catalogoActivoService.registrarActivoIndividual(dto));
        }

        @Test
        void testListarPorAmbiente() {
                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(1);
                activo.setCodigoPatrimonial("PAT-001");

                when(activoFijoRepository.findByAmbiente_IdAmbienteAndMarcaBajaFalse(1)).thenReturn(List.of(activo));

                List<ActivoFijoDTO> list = catalogoActivoService.listarPorAmbiente(1);
                assertEquals(1, list.size());
                assertEquals("PAT-001", list.get(0).getCodigoPatrimonial());
        }

        @Test
        void testActualizarEstadoFisico() {
                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(1);
                activo.setEstadoFisico(1);
                activo.setEsOperativo(true);
                activo.setMarcaBaja(false);

                when(activoFijoRepository.findById(1)).thenReturn(Optional.of(activo));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));

                ActivoFijoDTO res = catalogoActivoService.actualizarEstadoFisico(1, 703, 5);

                assertNotNull(res);
                assertEquals(703, res.getEstadoFisico());
                verify(activoFijoRepository).save(activo);
        }

        @Test
        void testActualizarEstadoFisico_Irreparable_SetsInoperativo() {
                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(1);
                activo.setEstadoFisico(1);
                activo.setEsOperativo(true);
                activo.setMarcaBaja(false);

                when(activoFijoRepository.findById(1)).thenReturn(Optional.of(activo));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));

                ActivoFijoDTO res = catalogoActivoService.actualizarEstadoFisico(1, 4, 5);

                assertNotNull(res);
                assertEquals(4, res.getEstadoFisico());
                assertEquals(false, res.getEsOperativo());
                verify(activoFijoRepository).save(activo);
        }

        @Test
        void testCambiarOperatividad() {
                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(1);
                activo.setEsOperativo(false);
                activo.setMarcaBaja(false);

                when(activoFijoRepository.findById(1)).thenReturn(Optional.of(activo));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));

                ActivoFijoDTO res = catalogoActivoService.cambiarOperatividad(1, true, 2);

                assertNotNull(res);
                assertEquals(true, res.getEsOperativo());
                verify(activoFijoRepository).save(activo);
        }

        @Test
        void testConsultarPublicoPorCodigo() {
                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(1);
                activo.setCodigoPatrimonial("PAT-001");

                when(activoFijoRepository.findByCodigoPatrimonialAndMarcaBajaFalse("PAT-001"))
                                .thenReturn(Optional.of(activo));

                ActivoFijoDTO res = catalogoActivoService.consultarPublicoPorCodigo("PAT-001");
                assertNotNull(res);
                assertEquals("PAT-001", res.getCodigoPatrimonial());
        }

        @Test
        void testReportarAnomaliaPublica() {
                DenunciaPublicaCreateDTO dto = DenunciaPublicaCreateDTO.builder()
                                .codigoPatrimonial("PAT-001")
                                .descripcionAnomalia("Pupitre en venta")
                                .ubicacionAvistamiento("Feria 16 de Julio")
                                .build();

                catalogoActivoService.reportarAnomaliaPublica(dto);

                verify(notificacionService).crearNotificacion(any(NotificacionCreateDTO.class));
        }

        @Test
        void testCalcularDeficitPorInfraestructura_DeficitCritico() {
                SieInfraestructura infra = new SieInfraestructura();
                infra.setIdSieInfraestructura(1);
                infra.setCodigoSieInfraestructura("SIE-001");
                infra.setNombreEdificio("Colegio A");

                UnidadEducativa ue = new UnidadEducativa();
                ue.setCantidadEstudiantes(400);

                when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
                when(unidadEducativaRepository
                                .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(1))
                                .thenReturn(List.of(ue));
                when(activoFijoRepository
                                .countByAmbiente_SieInfraestructura_IdSieInfraestructuraAndEsOperativoTrueAndMarcaBajaFalseAndEstadoLegalAndCatalogoBien_Categoria(
                                                1, 1, 1))
                                .thenReturn(350L);

                DeficitMobiliarioDTO res = catalogoActivoService.calcularDeficitPorInfraestructura(1);

                assertNotNull(res);
                assertEquals(400, res.getMatriculaMaximaTurno());
                assertEquals(350L, res.getTotalMobiliarioOperativo());
                assertEquals(-50L, res.getDiferenciaDeficitSuperavit());
                assertEquals("DEFICIT_CRITICO", res.getEstadoSemaforo());
        }

        @Test
        void testCalcularDeficitPorInfraestructura_ExcluyeOtrasCategoriasYMarcadosBaja() {
                SieInfraestructura infra = new SieInfraestructura();
                infra.setIdSieInfraestructura(2);
                infra.setCodigoSieInfraestructura("SIE-002");
                infra.setNombreEdificio("Colegio B");

                UnidadEducativa ue = new UnidadEducativa();
                ue.setCantidadEstudiantes(250);

                when(sieInfraestructuraRepository.findById(2)).thenReturn(Optional.of(infra));
                when(unidadEducativaRepository
                                .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(2))
                                .thenReturn(List.of(ue));
                // El repositorio filtra estrictamente por categoria = 1 (Mobiliario), operativo
                // = true, marcaBaja = false y estadoLegal = 1.
                // Si existen 80 computadoras (Cat 2) y 30 activos dados de baja, no se cuentan
                // aquí:
                when(activoFijoRepository
                                .countByAmbiente_SieInfraestructura_IdSieInfraestructuraAndEsOperativoTrueAndMarcaBajaFalseAndEstadoLegalAndCatalogoBien_Categoria(
                                                2, 1, 1))
                                .thenReturn(200L);

                DeficitMobiliarioDTO res = catalogoActivoService.calcularDeficitPorInfraestructura(2);

                assertNotNull(res);
                assertEquals(250, res.getMatriculaMaximaTurno());
                assertEquals(200L, res.getTotalMobiliarioOperativo());
                assertEquals(-50L, res.getDiferenciaDeficitSuperavit());
                assertEquals("DEFICIT_CRITICO", res.getEstadoSemaforo());
                verify(activoFijoRepository)
                                .countByAmbiente_SieInfraestructura_IdSieInfraestructuraAndEsOperativoTrueAndMarcaBajaFalseAndEstadoLegalAndCatalogoBien_Categoria(
                                                2, 1, 1);
        }

        @Test
        void testListarActivosParaDirector_FusionSinDuplicados() {
                bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura sie2 = new bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura();
                sie2.setIdSieInfraestructura(50);

                UnidadEducativa ue2 = new UnidadEducativa();
                ue2.setIdUe(2);
                ue2.setSieInfraestructura(sie2);

                Usuario dir4 = new Usuario();
                dir4.setIdUsuario(4);
                dir4.setRol(4);
                dir4.setUnidadEducativa(ue2);

                Ambiente ambUe2 = new Ambiente();
                ambUe2.setIdAmbiente(201);
                ambUe2.setTipoUso(1); // Exclusivo
                ambUe2.setUnidadEducativa(ue2);
                ambUe2.setSieInfraestructura(sie2);

                UnidadEducativa ue1 = new UnidadEducativa();
                ue1.setIdUe(1);

                Ambiente ambUe1 = new Ambiente();
                ambUe1.setIdAmbiente(101);
                ambUe1.setTipoUso(1);
                ambUe1.setUnidadEducativa(ue1);

                ActivoFijo a1 = new ActivoFijo();
                a1.setIdActivo(1);
                a1.setCodigoPatrimonial("PAT-001");
                a1.setAmbiente(ambUe2);
                a1.setUsuarioCustodio(4);
                a1.setMarcaBaja(false);

                ActivoFijo a2 = new ActivoFijo();
                a2.setIdActivo(2);
                a2.setCodigoPatrimonial("PAT-002");
                a2.setAmbiente(ambUe2);
                a2.setUsuarioCustodio(4);
                a2.setMarcaBaja(false);

                ActivoFijo a3 = new ActivoFijo();
                a3.setIdActivo(3);
                a3.setCodigoPatrimonial("PAT-003");
                a3.setAmbiente(ambUe1);
                a3.setUsuarioCustodio(4); // Saliente de UE 1 aún a su custodia
                a3.setMarcaBaja(false);

                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dir4));
                when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(4))
                                .thenReturn(Optional.of(ue2));
                when(unidadEducativaRepository.findById(2)).thenReturn(Optional.of(ue2));
                when(activoFijoRepository.findActivosPorInfraestructuraConAmbiente(50))
                                .thenReturn(List.of(a1, a2));
                when(activoFijoRepository.findByUsuarioCustodioAndMarcaBajaFalse(4)).thenReturn(List.of(a2, a3));

                List<ActivoFijoDTO> resultado = catalogoActivoService.listarActivosParaDirector(4);

                assertNotNull(resultado);
                // Debe contener A1, A2 y A3 sin duplicar A2
                assertEquals(3, resultado.size());
                List<Integer> ids = resultado.stream().map(ActivoFijoDTO::getIdActivo).toList();
                assertTrue(ids.contains(1));
                assertTrue(ids.contains(2));
                assertTrue(ids.contains(3));
        }

        @Test
        void testGestionarActivoEnAula_DirectorSalienteBloqueado() {
                UnidadEducativa ue1 = new UnidadEducativa();
                ue1.setIdUe(1);

                Ambiente amb1 = new Ambiente();
                amb1.setIdAmbiente(10);
                amb1.setUnidadEducativa(ue1);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(30);
                activo.setAmbiente(amb1);

                Usuario dir = new Usuario();
                dir.setIdUsuario(4);
                dir.setRol(4);

                bo.gob.lapaz.geopatedu.inventario.dto.GestionAulaDTO dto = bo.gob.lapaz.geopatedu.inventario.dto.GestionAulaDTO
                                .builder()
                                .idUsuario(4)
                                .estadoFisico(1)
                                .esOperativo(true)
                                .observacion("Intento de cambio en UE saliente")
                                .build();

                when(activoFijoRepository.findById(30)).thenReturn(Optional.of(activo));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dir));
                when(relevoCustodiaRepository
                                .existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                                                org.mockito.ArgumentMatchers.eq(1), org.mockito.ArgumentMatchers.eq(4),
                                                any()))
                                .thenReturn(true);

                IllegalStateException ex = assertThrows(IllegalStateException.class,
                                () -> catalogoActivoService.gestionarActivoEnAula(30, dto));

                assertTrue(ex.getMessage().contains(
                                "Usted se encuentra en proceso de Relevo de Custodia como Director Saliente en esta Unidad Educativa; únicamente tiene habilitadas las funciones mínimas de entrega de inventario y carga del acta firmada."));
        }

        @Test
        void testGestionarActivoEnAula_DirectorEntrantePermitido() {
                UnidadEducativa ue2 = new UnidadEducativa();
                ue2.setIdUe(2);

                Ambiente amb2 = new Ambiente();
                amb2.setIdAmbiente(20);
                amb2.setUnidadEducativa(ue2);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(40);
                activo.setAmbiente(amb2);
                activo.setEstadoFisico(1);
                activo.setEsOperativo(true);

                Usuario dir = new Usuario();
                dir.setIdUsuario(4);
                dir.setRol(4);

                bo.gob.lapaz.geopatedu.inventario.dto.GestionAulaDTO dto = bo.gob.lapaz.geopatedu.inventario.dto.GestionAulaDTO
                                .builder()
                                .idUsuario(4)
                                .estadoFisico(2)
                                .esOperativo(true)
                                .observacion("Cambio permitido en UE entrante")
                                .build();

                when(activoFijoRepository.findById(40)).thenReturn(Optional.of(activo));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dir));
                when(relevoCustodiaRepository
                                .existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                                                org.mockito.ArgumentMatchers.eq(2), org.mockito.ArgumentMatchers.eq(4),
                                                any()))
                                .thenReturn(false);
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));

                ActivoFijoDTO res = catalogoActivoService.gestionarActivoEnAula(40, dto);

                assertNotNull(res);
                assertEquals(2, activo.getEstadoFisico());
                verify(activoFijoRepository).save(activo);
        }

        @Test
        void testGestionarActivoEnAula_ReubicacionAAmbienteExclusivoSinUe_Lanza400() {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(1);

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(10);
                ue.setSieInfraestructura(sie);

                Ambiente origen = new Ambiente();
                origen.setIdAmbiente(1);
                origen.setSieInfraestructura(sie);
                origen.setUnidadEducativa(ue);
                origen.setTipoUso(1);

                Ambiente destinoExclSinUe = new Ambiente();
                destinoExclSinUe.setIdAmbiente(2);
                destinoExclSinUe.setSieInfraestructura(sie);
                destinoExclSinUe.setTipoUso(1);
                destinoExclSinUe.setUnidadEducativa(null);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(101);
                activo.setAmbiente(origen);
                activo.setMarcaBaja(false);

                Usuario director = new Usuario();
                director.setIdUsuario(4);
                director.setRol(4);
                director.setUnidadEducativa(ue);

                when(activoFijoRepository.findById(101)).thenReturn(Optional.of(activo));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
                when(ambienteRepository.findById(2)).thenReturn(Optional.of(destinoExclSinUe));

                bo.gob.lapaz.geopatedu.inventario.dto.GestionAulaDTO dto = bo.gob.lapaz.geopatedu.inventario.dto.GestionAulaDTO
                                .builder()
                                .idUsuario(4)
                                .idAmbiente(2)
                                .observacion("Traslado a aula exclusiva sin UE")
                                .build();

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> catalogoActivoService.gestionarActivoEnAula(101, dto));
                assertTrue(ex.getMessage().contains("no tiene una Unidad Educativa asignada"));
        }

        @Test
        void testGestionarActivoEnAula_DirectorReubicaAAmbienteExclusivoDeOtraUe_Lanza403() {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(1);

                UnidadEducativa ue1 = new UnidadEducativa();
                ue1.setIdUe(10);
                ue1.setSieInfraestructura(sie);

                UnidadEducativa ue2 = new UnidadEducativa();
                ue2.setIdUe(20);
                ue2.setSieInfraestructura(sie);

                Ambiente origen = new Ambiente();
                origen.setIdAmbiente(1);
                origen.setSieInfraestructura(sie);
                origen.setUnidadEducativa(ue1);
                origen.setTipoUso(1);

                Ambiente destinoExclOtraUe = new Ambiente();
                destinoExclOtraUe.setIdAmbiente(3);
                destinoExclOtraUe.setSieInfraestructura(sie);
                destinoExclOtraUe.setTipoUso(1);
                destinoExclOtraUe.setUnidadEducativa(ue2);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(102);
                activo.setAmbiente(origen);
                activo.setMarcaBaja(false);

                Usuario director = new Usuario();
                director.setIdUsuario(4);
                director.setRol(4);
                director.setUnidadEducativa(ue1);

                when(activoFijoRepository.findById(102)).thenReturn(Optional.of(activo));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
                when(ambienteRepository.findById(3)).thenReturn(Optional.of(destinoExclOtraUe));

                bo.gob.lapaz.geopatedu.inventario.dto.GestionAulaDTO dto = bo.gob.lapaz.geopatedu.inventario.dto.GestionAulaDTO
                                .builder()
                                .idUsuario(4)
                                .idAmbiente(3)
                                .observacion("Traslado a aula de otra UE")
                                .build();

                SecurityException ex = assertThrows(SecurityException.class,
                                () -> catalogoActivoService.gestionarActivoEnAula(102, dto));
                assertTrue(ex.getMessage().contains("No puede reubicar activos a un ambiente exclusivo de otra Unidad Educativa"));
        }

        @Test
        void testRegistrarActivoIndividual_AmbienteCompartido_ResuelveCustodioDirectorResponsable() {
                Ambiente ambCompartido = new Ambiente();
                ambCompartido.setIdAmbiente(2);
                ambCompartido.setTipoUso(2); // Compartido

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(1);

                ActivoFijoCreateDTO dto = ActivoFijoCreateDTO.builder()
                                .codigoPatrimonial("COMP-ALTA-001")
                                .idAmbiente(2)
                                .idCatalogo(1)
                                .usuarioCustodio(99) // Solicitante o fallback
                                .origenAdquisicion(1)
                                .estadoFisico(1)
                                .build();

                when(activoFijoRepository.existsByCodigoPatrimonial("COMP-ALTA-001")).thenReturn(false);
                when(ambienteRepository.findById(2)).thenReturn(Optional.of(ambCompartido));
                when(catalogoBienRepository.findById(1)).thenReturn(Optional.of(cat));
                when(resolutorCustodioService.resolverCustodioPorAmbiente(ambCompartido, 99)).thenReturn(8); // Director
                                                                                                             // responsable
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> {
                        ActivoFijo a = i.getArgument(0);
                        a.setIdActivo(500);
                        return a;
                });

                ActivoFijoDTO res = catalogoActivoService.registrarActivoIndividual(dto);

                assertNotNull(res);
                assertEquals(8, res.getUsuarioCustodio());
                verify(resolutorCustodioService).resolverCustodioPorAmbiente(ambCompartido, 99);
                verify(activoFijoRepository).save(any(ActivoFijo.class));
        }

        @Test
        void testGestionarActivoEnAula_CambioAmbiente_RecalculaCustodioYRegistraHistorial() {
                Ambiente origen = new Ambiente();
                origen.setIdAmbiente(1);
                origen.setTipoUso(1);

                Ambiente destino = new Ambiente();
                destino.setIdAmbiente(2);
                destino.setTipoUso(2); // Traslado hacia ambiente compartido

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(100);
                activo.setCodigoPatrimonial("ACT-GEST-100");
                activo.setAmbiente(origen);
                activo.setUsuarioCustodio(4); // Custodio anterior

                bo.gob.lapaz.geopatedu.inventario.dto.GestionAulaDTO dto = bo.gob.lapaz.geopatedu.inventario.dto.GestionAulaDTO
                                .builder()
                                .idUsuario(4)
                                .idAmbiente(2) // Cambio de ambiente
                                .observacion("Reubicación a cancha compartida")
                                .build();

        when(activoFijoRepository.findById(100)).thenReturn(Optional.of(activo));
        when(ambienteRepository.findById(2)).thenReturn(Optional.of(destino));
        when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));

                ActivoFijoDTO res = catalogoActivoService.gestionarActivoEnAula(100, dto);

        assertNotNull(res);
        assertEquals(4, activo.getUsuarioCustodio());
        assertEquals(destino, activo.getAmbiente());
        verify(historialMovimientoRepository)
                .save(org.mockito.ArgumentMatchers.argThat(mov -> mov.getTipoMovimiento() == 2 &&
                        Integer.valueOf(4).equals(mov.getUsuarioReceptor()) &&
                        mov.getAmbienteDestino().equals(destino)));
    }

        @Test
        void testGestionarActivoEnAula_NivelIncompatible_Rechazado() {
                Ambiente origen = new Ambiente();
                origen.setIdAmbiente(1);

                Ambiente destinoSecundaria = new Ambiente();
                destinoSecundaria.setIdAmbiente(2);
                destinoSecundaria.setNivelEscolar(3); // 3 = Secundaria

                CatalogoBien catInicial = new CatalogoBien();
                catInicial.setIdCatalogo(10);
                catInicial.setNivelRecomendado(1); // 1 = Inicial

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(15);
                activo.setCodigoPatrimonial("PAT-INI-001");
                activo.setAmbiente(origen);
                activo.setCatalogoBien(catInicial);

                GestionAulaDTO dto = GestionAulaDTO.builder()
                                .idUsuario(4)
                                .idAmbiente(2)
                                .observacion("Traslado a aula de secundaria")
                                .build();

                when(activoFijoRepository.findById(15)).thenReturn(Optional.of(activo));
                when(ambienteRepository.findById(2)).thenReturn(Optional.of(destinoSecundaria));

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> catalogoActivoService.gestionarActivoEnAula(15, dto));

                assertTrue(ex.getMessage().contains("Incompatibilidad de nivel"));
        }

        @Test
        void testGestionarActivoEnAula_ActivoCongelado_Rechazado() {
                Ambiente origen = new Ambiente();
                origen.setIdAmbiente(1);

                Ambiente destino = new Ambiente();
                destino.setIdAmbiente(2);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(16);
                activo.setCodigoPatrimonial("PAT-FROZEN-001");
                activo.setAmbiente(origen);
                activo.setEstadoLegal(3); // 3 = En tramite de baja / congelado

                GestionAulaDTO dto = GestionAulaDTO.builder()
                                .idUsuario(4)
                                .idAmbiente(2)
                                .observacion("Intento de traslado de activo congelado")
                                .build();

                when(activoFijoRepository.findById(16)).thenReturn(Optional.of(activo));
                when(ambienteRepository.findById(2)).thenReturn(Optional.of(destino));

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> catalogoActivoService.gestionarActivoEnAula(16, dto));

                assertTrue(ex.getMessage().contains("congelado por trámite de baja")
                                || ex.getMessage().contains("congelado por tramite de baja"));
        }

        @Test
        void testGestionarActivoEnAula_ActivoDadoDeBaja_Rechazado() {
                Ambiente origen = new Ambiente();
                origen.setIdAmbiente(1);

                Ambiente destino = new Ambiente();
                destino.setIdAmbiente(2);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(17);
                activo.setCodigoPatrimonial("PAT-BAJA-001");
                activo.setAmbiente(origen);
                activo.setMarcaBaja(true); // dado de baja logica

                GestionAulaDTO dto = GestionAulaDTO.builder()
                                .idUsuario(4)
                                .idAmbiente(2)
                                .observacion("Intento de reubicar activo con baja logica")
                                .build();

                when(activoFijoRepository.findById(17)).thenReturn(Optional.of(activo));

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> catalogoActivoService.gestionarActivoEnAula(17, dto));

                assertTrue(ex.getMessage().contains("congelado por trámite de baja")
                                || ex.getMessage().contains("congelado por tramite de baja"));
        }

        @Test
        void testGestionarActivoEnAula_CambioEstadoSinMover_Permitido() {
                Ambiente ambienteActual = new Ambiente();
                ambienteActual.setIdAmbiente(1);
                ambienteActual.setNivelEscolar(3); // Secundaria

                CatalogoBien catInicial = new CatalogoBien();
                catInicial.setIdCatalogo(10);
                catInicial.setNivelRecomendado(1); // Inicial

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(18);
                activo.setCodigoPatrimonial("PAT-ACT-018");
                activo.setAmbiente(ambienteActual);
                activo.setCatalogoBien(catInicial);
                activo.setEstadoFisico(1);
                activo.setEsOperativo(true);
                activo.setEstadoLegal(3); // Congelado

                GestionAulaDTO dto = GestionAulaDTO.builder()
                                .idUsuario(4)
                                .idAmbiente(1) // Mismo ambiente
                                .estadoFisico(3) // Cambia a Malo
                                .esOperativo(false)
                                .observacion("Ajuste de deterioro fisico sin mover ambiente")
                                .build();

                when(activoFijoRepository.findById(18)).thenReturn(Optional.of(activo));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));

                ActivoFijoDTO res = catalogoActivoService.gestionarActivoEnAula(18, dto);

                assertNotNull(res);
                assertEquals(3, activo.getEstadoFisico());
                assertEquals(false, activo.getEsOperativo());
                assertEquals(ambienteActual, activo.getAmbiente());
                verify(activoFijoRepository).save(activo);
        }

        @Test
        void testGestionarActivoEnAula_Rol5Secretaria_CambioAmbiente_Rechazado() {
                Ambiente origen = new Ambiente();
                origen.setIdAmbiente(1);

                Ambiente destino = new Ambiente();
                destino.setIdAmbiente(2);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(19);
                activo.setCodigoPatrimonial("PAT-SEC-019");
                activo.setAmbiente(origen);

                Usuario sec = new Usuario();
                sec.setIdUsuario(5);
                sec.setRol(5);

                GestionAulaDTO dto = GestionAulaDTO.builder()
                                .idUsuario(5)
                                .idAmbiente(2) // Intento de cambio de ambiente por Secretaría
                                .observacion("Secretaría intentando mover activo")
                                .build();

                when(activoFijoRepository.findById(19)).thenReturn(Optional.of(activo));
                when(usuarioRepository.findById(5)).thenReturn(Optional.of(sec));

        SecurityException ex = assertThrows(SecurityException.class,
                () -> catalogoActivoService.gestionarActivoEnAula(19, dto));

        assertTrue(ex.getMessage().contains("La Secretaría no está autorizada para reubicar activos entre aulas"));
    }

        @Test
        void testGestionarActivoEnAula_Rol5Secretaria_CambioEstadoSinMover_Permitido() {
                Ambiente ambiente = new Ambiente();
                ambiente.setIdAmbiente(1);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(20);
                activo.setCodigoPatrimonial("PAT-SEC-020");
                activo.setAmbiente(ambiente);
                activo.setEstadoFisico(1);
                activo.setEsOperativo(true);

                Usuario sec = new Usuario();
                sec.setIdUsuario(5);
                sec.setRol(5);

                GestionAulaDTO dto = GestionAulaDTO.builder()
                                .idUsuario(5)
                                .idAmbiente(1) // Mismo ambiente
                                .estadoFisico(2) // Regular
                                .esOperativo(true)
                                .observacion("Secretaría registrando desgaste fisico")
                                .build();

                when(activoFijoRepository.findById(20)).thenReturn(Optional.of(activo));
                when(usuarioRepository.findById(5)).thenReturn(Optional.of(sec));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));

                ActivoFijoDTO res = catalogoActivoService.gestionarActivoEnAula(20, dto);

                assertNotNull(res);
                assertEquals(2, activo.getEstadoFisico());
                assertEquals(ambiente, activo.getAmbiente());
                verify(activoFijoRepository).save(activo);
        }

        @Test
        void testGestionarActivoEnAula_Rol4Director_CambioAmbiente_Permitido() {
                Ambiente origen = new Ambiente();
                origen.setIdAmbiente(1);

                Ambiente destino = new Ambiente();
                destino.setIdAmbiente(2);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(21);
                activo.setCodigoPatrimonial("PAT-DIR-021");
                activo.setAmbiente(origen);
                activo.setUsuarioCustodio(4);

                Usuario dir = new Usuario();
                dir.setIdUsuario(4);
                dir.setRol(4);

                GestionAulaDTO dto = GestionAulaDTO.builder()
                                .idUsuario(4)
                                .idAmbiente(2) // Cambio de ambiente por Director
                                .observacion("Director reubicando activo a nueva aula")
                                .build();

                when(activoFijoRepository.findById(21)).thenReturn(Optional.of(activo));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dir));
                when(ambienteRepository.findById(2)).thenReturn(Optional.of(destino));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));

                ActivoFijoDTO res = catalogoActivoService.gestionarActivoEnAula(21, dto);

                assertNotNull(res);
                assertEquals(destino, activo.getAmbiente());
                verify(activoFijoRepository).save(activo);
        }

        @Test
        void testGestionarActivoEnAula_Rol4Director_OtroCustodio_RechazadoConSecurityException() {
                Ambiente origen = new Ambiente();
                origen.setIdAmbiente(1);

                Ambiente destino = new Ambiente();
                destino.setIdAmbiente(2);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(22);
                activo.setCodigoPatrimonial("PAT-DIR-022");
                activo.setAmbiente(origen);
                activo.setUsuarioCustodio(12); // Custodio es otro usuario

                Usuario dir = new Usuario();
                dir.setIdUsuario(4);
                dir.setRol(4);

                GestionAulaDTO dto = GestionAulaDTO.builder()
                                .idUsuario(4)
                                .idAmbiente(2)
                                .observacion("Intento de reubicación sin ser custodio")
                                .build();

                when(activoFijoRepository.findById(22)).thenReturn(Optional.of(activo));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dir));

                SecurityException ex = assertThrows(SecurityException.class,
                                () -> catalogoActivoService.gestionarActivoEnAula(22, dto));

        assertTrue(ex.getMessage().contains("Acceso denegado"));
    }

        @Test
        void testFormatearNombreCategoria_Categorias1a7() {
                assertEquals("Mobiliario Escolar", CatalogoActivoServiceImpl.formatearNombreCategoria(1));
                assertEquals("Equipamiento Tecnológico y Computación",
                                CatalogoActivoServiceImpl.formatearNombreCategoria(2));
                assertEquals("Equipamiento de Laboratorio", CatalogoActivoServiceImpl.formatearNombreCategoria(3));
                assertEquals("Maquinaria, Herramientas y Enseres",
                                CatalogoActivoServiceImpl.formatearNombreCategoria(4));
                assertEquals("Equipamiento Deportivo y Educación Física",
                                CatalogoActivoServiceImpl.formatearNombreCategoria(5));
                assertEquals("Equipamiento de Educación Musical",
                                CatalogoActivoServiceImpl.formatearNombreCategoria(6));
                assertEquals("Juegos y Material Didáctico", CatalogoActivoServiceImpl.formatearNombreCategoria(7));
                assertEquals("Clasificador General", CatalogoActivoServiceImpl.formatearNombreCategoria(505));
        }

        @Test
        void testListarCatalogoActivo_ResuelveCategorias5a7DesdeConceptos() {
                CatalogoBien balon = new CatalogoBien();
                balon.setIdCatalogo(26);
                balon.setCodigoClasificador("45210");
                balon.setNombreBien("Set de Balones Deportivos");
                balon.setCategoria(5);
                balon.setNivelRecomendado(3);
                balon.setDescripcion("Balones reglamentarios");
                balon.setMarcaBaja(false);

                CatalogoBien banda = new CatalogoBien();
                banda.setIdCatalogo(23);
                banda.setCodigoClasificador("45140");
                banda.setNombreBien("Instrumento Musical de Banda Escolar");
                banda.setCategoria(6);
                banda.setNivelRecomendado(203);
                banda.setDescripcion("Instrumento de percusión o viento");
                banda.setMarcaBaja(false);

                CatalogoBien ajedrez = new CatalogoBien();
                ajedrez.setIdCatalogo(36);
                ajedrez.setCodigoClasificador("45430");
                ajedrez.setNombreBien("Tablero y Piezas de Ajedrez Escolar");
                ajedrez.setCategoria(7);
                ajedrez.setNivelRecomendado(202);
                ajedrez.setDescripcion("Set de ajedrez educativo");
                ajedrez.setMarcaBaja(false);

                Concepto c5 = new Concepto();
                c5.setGrupoId(6);
                c5.setCodigo(5);
                c5.setDescripcion("Equipamiento Deportivo y Educación Física");

                Concepto c6 = new Concepto();
                c6.setGrupoId(6);
                c6.setCodigo(6);
                c6.setDescripcion("Equipamiento de Educación Musical");

                Concepto c7 = new Concepto();
                c7.setGrupoId(6);
                c7.setCodigo(7);
                c7.setDescripcion("Juegos y Material Didáctico");

                when(catalogoBienRepository.findCatalogoActivo()).thenReturn(List.of(balon, banda, ajedrez));
                when(conceptoRepository.findByGrupoIdAndMarcaBajaFalseOrderByCodigoAsc(6))
                                .thenReturn(List.of(c5, c6, c7));

                List<CatalogoBienDTO> resultado = catalogoActivoService.listarCatalogoActivo();

                assertEquals(3, resultado.size());
                assertEquals("Equipamiento Deportivo y Educación Física", resultado.get(0).getNombreCategoria());
                assertEquals("Equipamiento de Educación Musical", resultado.get(1).getNombreCategoria());
                assertEquals("Juegos y Material Didáctico", resultado.get(2).getNombreCategoria());
        }

        @Test
        void testListarCatalogoActivo_ResuelveCategoriaDinamicaNueva8DesdeConceptos() {
                CatalogoBien camara = new CatalogoBien();
                camara.setIdCatalogo(38);
                camara.setCodigoClasificador("45510");
                camara.setNombreBien("Cámara Fotográfica Institucional");
                camara.setCategoria(8);
                camara.setNivelRecomendado(203);
                camara.setDescripcion("Cámara DSLR para registro de actividades escolares");
                camara.setMarcaBaja(false);

                Concepto c8 = new Concepto();
                c8.setConceptoId(69);
                c8.setGrupoId(6);
                c8.setCodigo(8);
                c8.setDescripcion("Equipamiento Audiovisual y Multimedia");

                when(catalogoBienRepository.findCatalogoActivo()).thenReturn(List.of(camara));
                when(conceptoRepository.findByGrupoIdAndMarcaBajaFalseOrderByCodigoAsc(6)).thenReturn(List.of(c8));

                List<CatalogoBienDTO> resultado = catalogoActivoService.listarCatalogoActivo();

                assertEquals(1, resultado.size());
                assertEquals(8, resultado.get(0).getCategoria());
                assertEquals("Equipamiento Audiovisual y Multimedia", resultado.get(0).getNombreCategoria());
                assertTrue(!"Clasificador General".equals(resultado.get(0).getNombreCategoria()));
        }

        @Test
        void testRegistrarItemCatalogo_CodigoDuplicado_LanzaIllegalArgumentException() {
                Usuario adminUbm = new Usuario();
                adminUbm.setIdUsuario(1);
                adminUbm.setRol(1);
                adminUbm.setMarcaBaja(false);

                CatalogoBienCreateDTO dto = CatalogoBienCreateDTO.builder()
                                .codigoClasificador(" 43110 ")
                                .nombreBien("Pupitre Duplicado")
                                .categoria(1)
                                .nivelRecomendado(2)
                                .descripcion("Descripción válida")
                                .usuarioCreacion(1)
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                when(catalogoBienRepository.existsByCodigoClasificadorIgnoreCase("43110")).thenReturn(true);

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> catalogoActivoService.registrarItemCatalogo(dto));
                assertTrue(ex.getMessage().contains("43110"));
        }

        @Test
        void testEditarBajaYReactivarCatalogo_RegistraBitacoraLegible() {
                Usuario adminUbm = new Usuario();
                adminUbm.setIdUsuario(1);
                adminUbm.setRol(1);
                adminUbm.setMarcaBaja(false);

                CatalogoBien existente = new CatalogoBien();
                existente.setIdCatalogo(50);
                existente.setCodigoClasificador("43110");
                existente.setNombreBien("Pupitre Escolar");
                existente.setCategoria(1);
                existente.setNivelRecomendado(2);
                existente.setDescripcion("Pupitre estándar");
                existente.setMarcaBaja(false);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                when(catalogoBienRepository.findById(50)).thenReturn(Optional.of(existente));
                when(catalogoBienRepository.existsByCodigoClasificadorIgnoreCaseAndIdCatalogoNot("43111", 50))
                                .thenReturn(false);
                when(catalogoBienRepository.save(any(CatalogoBien.class))).thenAnswer(i -> i.getArgument(0));

                bo.gob.lapaz.geopatedu.inventario.dto.CatalogoBienUpdateDTO upd = bo.gob.lapaz.geopatedu.inventario.dto.CatalogoBienUpdateDTO
                                .builder()
                                .codigoClasificador("43111")
                                .nombreBien("Pupitre Escolar Reforzado")
                                .categoria(1)
                                .nivelRecomendado(3)
                                .descripcion("Estructura metálica reforzada")
                                .usuarioModificacion(1)
                                .build();

                CatalogoBienDTO editado = catalogoActivoService.actualizarItemCatalogo(50, upd);
                assertEquals("43111", editado.getCodigoClasificador());
                assertEquals(3, editado.getNivelRecomendado());
                assertEquals("Secundaria", editado.getNombreNivelRecomendado());

                CatalogoBienDTO bajado = catalogoActivoService.darBajaItemCatalogo(50, 1);
                assertTrue(Boolean.TRUE.equals(bajado.getMarcaBaja()));

                CatalogoBienDTO reactivado = catalogoActivoService.reactivarItemCatalogo(50, 1);
                assertTrue(Boolean.FALSE.equals(reactivado.getMarcaBaja()));

                org.mockito.ArgumentCaptor<bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO> captor = org.mockito.ArgumentCaptor
                                .forClass(bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO.class);
                verify(bitacoraAuditoriaService, org.mockito.Mockito.times(3)).registrarEvento(captor.capture());

                List<bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO> logs = captor.getAllValues();
                assertEquals("EDICION_CATALOGO", logs.get(0).getAccionRealizada());
                assertEquals("catalogo_bienes", logs.get(0).getTablaAfectada());
                assertEquals("BAJA_CATALOGO", logs.get(1).getAccionRealizada());
                assertEquals("REACTIVACION_CATALOGO", logs.get(2).getAccionRealizada());
        }

        @Test
        void testListarCustodiosParaReporte_PermitidoParaUbmYDme_BloqueadoParaOtrosRoles() {
                Usuario dme = new Usuario();
                dme.setIdUsuario(3);
                dme.setRol(3);
                dme.setMarcaBaja(false);

                Usuario director = new Usuario();
                director.setIdUsuario(4);
                director.setRol(4);
                director.setCarnetIdentidad("4892110 LP");
                director.setNombres("Víctor Hugo");
                director.setApellidos("Morales");
                director.setMarcaBaja(false);

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(10);
                ue.setNombreColegio("U.E. Simón Bolívar");
                ue.setCodigoSieAcademico("80730001");
                ue.setUsuarioDirectorTitularActual(4);

                when(usuarioRepository.findById(3)).thenReturn(Optional.of(dme));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
                when(activoFijoRepository.contarActivosVigentesAgrupadosPorCustodio())
                                .thenReturn(List.<Object[]>of(new Object[] { 4, 12L }));
                when(usuarioRepository.findByRolAndMarcaBajaFalseOrderByApellidosAsc(4))
                                .thenReturn(List.of(director));
                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue));

                List<CustodioReporteDTO> resultado = catalogoActivoService.listarCustodiosParaReporte(3);
                assertEquals(1, resultado.size());
                assertEquals(4, resultado.get(0).getIdUsuario());
                assertEquals("U.E. Simón Bolívar", resultado.get(0).getNombreColegio());
                assertEquals(12L, resultado.get(0).getTotalActivosCustodia());

                // Director (Rol 4) no debe poder listar custodios globales
                assertThrows(SecurityException.class, () -> catalogoActivoService.listarCustodiosParaReporte(4));
        }

        @Test
        void testGenerarPdfReporteAsignacionesFuncionario_RbacAgrupacionCodigoAnteriorYBitacora() {
                Usuario dme = new Usuario();
                dme.setIdUsuario(3);
                dme.setRol(3);
                dme.setNombres("Autoridad");
                dme.setApellidos("DME");
                dme.setMarcaBaja(false);

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(10);
                ue.setNombreColegio("U.E. Simón Bolívar");
                ue.setCodigoSieAcademico("80730001");
                ue.setUsuarioDirectorTitularActual(4);

                Usuario director = new Usuario();
                director.setIdUsuario(4);
                director.setRol(4);
                director.setCarnetIdentidad("4892110 LP");
                director.setNombres("Víctor Hugo");
                director.setApellidos("Morales");
                director.setUnidadEducativa(ue);
                director.setMarcaBaja(false);

                Usuario otroDirector = new Usuario();
                otroDirector.setIdUsuario(9);
                otroDirector.setRol(4);
                otroDirector.setMarcaBaja(false);

                Usuario secretaria = new Usuario();
                secretaria.setIdUsuario(5);
                secretaria.setRol(5);
                secretaria.setUnidadEducativa(ue);
                secretaria.setMarcaBaja(false);

                // Activo 1: Dotación
                SolicitudDotacion dot = new SolicitudDotacion();
                dot.setIdSolicitudDotacion(50);
                dot.setNumeroActaAsignacion("ACTA-DOT-2026-0050");
                dot.setFechaDictamen(LocalDateTime.of(2026, 5, 10, 10, 0));

                CatalogoBien cat = new CatalogoBien();
                cat.setNombreBien("Pupitre Escolar");
                cat.setDescripcion("Madera/Metal");

                Ambiente aula = new Ambiente();
                aula.setNombreAmbiente("Aula 101");

                ActivoFijo actDot = new ActivoFijo();
                actDot.setIdActivo(101);
                actDot.setCodigoPatrimonial("100000000000101");
                actDot.setCatalogoBien(cat);
                actDot.setAmbiente(aula);
                actDot.setEstadoFisico(1);
                actDot.setSolicitudDotacion(dot);
                actDot.setUsuarioCustodio(4);

                // Activo 2: Migrado con código antiguo
                ActivoFijo actMig = new ActivoFijo();
                actMig.setIdActivo(102);
                actMig.setCodigoPatrimonial("100000000000102");
                actMig.setCatalogoBien(cat);
                actMig.setAmbiente(aula);
                actMig.setEstadoFisico(2);
                actMig.setUsuarioCustodio(4);

                RegistroHistoricoCustodio rhc = new RegistroHistoricoCustodio();
                rhc.setIdHistoricoCustodio(7);
                RegistroHistoricoActivo rha = new RegistroHistoricoActivo();
                rha.setIdHistoricoActivo(700);
                rha.setRegistroHistoricoCustodio(rhc);
                ActivoHistorico ah = new ActivoHistorico();
                ah.setActivoFijo(actMig);
                ah.setRegistroHistoricoActivo(rha);
                ah.setFechaVinculacion(LocalDateTime.of(2026, 2, 1, 9, 0));

                CodigoAntiguoActivo codAnt = new CodigoAntiguoActivo();
                codAnt.setRegistroHistoricoActivo(rha);
                codAnt.setValorCodigo("SISPAM-7741");

                when(usuarioRepository.findById(3)).thenReturn(Optional.of(dme));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
                when(usuarioRepository.findById(5)).thenReturn(Optional.of(secretaria));
                when(usuarioRepository.findById(9)).thenReturn(Optional.of(otroDirector));
                when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ue));
                when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(4))
                                .thenReturn(Optional.of(ue));
                when(activoFijoRepository.findActivosVigentesPorCustodioConDetalle(4))
                                .thenReturn(List.of(actDot, actMig));
                when(activoHistoricoRepository.findByActivoFijo_IdActivoInConDetalle(List.of(101, 102)))
                                .thenReturn(List.of(ah));
                when(codigoAntiguoActivoRepository.findByRegistroHistoricoActivo_IdHistoricoActivoIn(List.of(700)))
                                .thenReturn(List.of(codAnt));
                when(historialMovimientoRepository
                                .findByActivoFijo_IdActivoInAndTipoMovimientoInOrderByFechaHoraMovimientoDesc(
                                                List.of(101, 102), List.of(1, 3, 4, 5)))
                                .thenReturn(List.of());
                when(generadorPdfService
                                .generarPdfReporteAsignacionesFuncionario(any(ReporteAsignacionesFuncionarioDTO.class)))
                                .thenReturn("%PDF-1.4-OK".getBytes());

                // 1. DME permitido
                byte[] pdfDme = catalogoActivoService.generarPdfReporteAsignacionesFuncionario(4, 3);
                assertNotNull(pdfDme);

                org.mockito.ArgumentCaptor<ReporteAsignacionesFuncionarioDTO> dtoCaptor = org.mockito.ArgumentCaptor
                                .forClass(ReporteAsignacionesFuncionarioDTO.class);
                verify(generadorPdfService).generarPdfReporteAsignacionesFuncionario(dtoCaptor.capture());

                ReporteAsignacionesFuncionarioDTO dtoEnviado = dtoCaptor.getValue();
                assertEquals(2, dtoEnviado.getTotalActivos());
                assertEquals(2, dtoEnviado.getBloques().size());
                assertEquals("MIGRACION-LOTE-7", dtoEnviado.getBloques().get(0).getFormularioRespaldo());
                assertEquals("SISPAM-7741", dtoEnviado.getBloques().get(0).getItems().get(0).getCodigoAnterior());
                assertEquals("ACTA-DOT-2026-0050", dtoEnviado.getBloques().get(1).getFormularioRespaldo());

                // Bitácora legible registrada
                org.mockito.ArgumentCaptor<bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO> logCaptor = org.mockito.ArgumentCaptor
                                .forClass(bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO.class);
                verify(bitacoraAuditoriaService).registrarEvento(logCaptor.capture());
                assertEquals("REPORTE_ASIGNACIONES_FUNCIONARIO", logCaptor.getValue().getAccionRealizada());

                // 2. Director otro custodio -> bloqueado
                assertThrows(SecurityException.class,
                                () -> catalogoActivoService.generarPdfReporteAsignacionesFuncionario(4, 9));

                // 3. Secretaría para Director Titular de su U.E. -> permitido; para otro
                // custodio -> bloqueado
                assertNotNull(catalogoActivoService.generarPdfReporteAsignacionesFuncionario(4, 5));
                assertThrows(SecurityException.class,
                                () -> catalogoActivoService.generarPdfReporteAsignacionesFuncionario(9, 5));
        }

        @Test
        void testGenerarPdfReporteAsignacionesFuncionario_CeroActivosVigentes_NoLanzaExcepcion() {
                Usuario adminUbm = new Usuario();
                adminUbm.setIdUsuario(1);
                adminUbm.setRol(1);
                adminUbm.setNombres("Admin");
                adminUbm.setApellidos("UBM");
                adminUbm.setMarcaBaja(false);

                Usuario directorSinBienes = new Usuario();
                directorSinBienes.setIdUsuario(12);
                directorSinBienes.setRol(4);
                directorSinBienes.setCarnetIdentidad("7712345 LP");
                directorSinBienes.setNombres("Ana");
                directorSinBienes.setApellidos("Paredes");
                directorSinBienes.setMarcaBaja(false);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                when(usuarioRepository.findById(12)).thenReturn(Optional.of(directorSinBienes));
                when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(12))
                                .thenReturn(Optional.empty());
                when(activoFijoRepository.findActivosVigentesPorCustodioConDetalle(12))
                                .thenReturn(List.of());
                when(activoFijoRepository.findByUsuarioCustodioAndMarcaBajaFalse(12))
                                .thenReturn(List.of());
                when(generadorPdfService
                                .generarPdfReporteAsignacionesFuncionario(any(ReporteAsignacionesFuncionarioDTO.class)))
                                .thenReturn("%PDF-1.4-EMPTY".getBytes());

                byte[] pdf = catalogoActivoService.generarPdfReporteAsignacionesFuncionario(12, 1);
                assertNotNull(pdf);

                org.mockito.ArgumentCaptor<ReporteAsignacionesFuncionarioDTO> dtoCaptor = org.mockito.ArgumentCaptor
                                .forClass(ReporteAsignacionesFuncionarioDTO.class);
                verify(generadorPdfService).generarPdfReporteAsignacionesFuncionario(dtoCaptor.capture());
                assertEquals(0, dtoCaptor.getValue().getTotalActivos());
                assertTrue(dtoCaptor.getValue().getBloques().isEmpty());
        }

        @Test
        void testRegistrarItemCatalogo_NombreBienDuplicadoIgnoreCase_Rechaza400() {
                Usuario adminUbm = new Usuario();
                adminUbm.setIdUsuario(1);
                adminUbm.setRol(1);
                adminUbm.setMarcaBaja(false);

                CatalogoBienCreateDTO dto = CatalogoBienCreateDTO.builder()
                                .codigoClasificador("43999")
                                .nombreBien("  PUPITRE UNIPERSONAL  ")
                                .categoria(1)
                                .descripcion("Descripción técnica de pupitre")
                                .usuarioCreacion(1)
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                when(catalogoBienRepository.existsByNombreBienIgnoreCaseAndMarcaBajaFalse("PUPITRE UNIPERSONAL"))
                                .thenReturn(true);

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> catalogoActivoService.registrarItemCatalogo(dto));
                assertTrue(ex.getMessage().contains("PUPITRE UNIPERSONAL"));
        }

        @Test
        void testRegistrarItemCatalogo_CategoriaInvalidaNegativa_Rechaza400() {
                CatalogoBienCreateDTO dto = CatalogoBienCreateDTO.builder()
                                .codigoClasificador("43998")
                                .nombreBien("Bien Categoria Invalida")
                                .categoria(-5)
                                .descripcion("Descripción válida")
                                .usuarioCreacion(1)
                                .build();

                assertThrows(IllegalArgumentException.class, () -> catalogoActivoService.registrarItemCatalogo(dto));
        }

        @Test
        void testDarBajaItemCatalogo_ConActivosODotacionesAbiertas_BloqueaIllegalStateException() {
                Usuario adminUbm = new Usuario();
                adminUbm.setIdUsuario(1);
                adminUbm.setRol(1);
                adminUbm.setMarcaBaja(false);

                CatalogoBien bien = new CatalogoBien();
                bien.setIdCatalogo(50);
                bien.setNombreBien("Pupitre en Uso");
                bien.setMarcaBaja(false);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                when(catalogoBienRepository.findById(50)).thenReturn(Optional.of(bien));
                when(activoFijoRepository.existsByCatalogoBien_IdCatalogoAndMarcaBajaFalse(50)).thenReturn(true);

                assertThrows(IllegalStateException.class, () -> catalogoActivoService.darBajaItemCatalogo(50, 1));

                // Sin activos vigentes pero con solicitud de dotación abierta -> también
                // bloquea
                bo.gob.lapaz.geopatedu.inventario.repository.SolicitudDotacionRepository solRepo = org.mockito.Mockito
                                .mock(bo.gob.lapaz.geopatedu.inventario.repository.SolicitudDotacionRepository.class);
                org.springframework.test.util.ReflectionTestUtils.setField(catalogoActivoService,
                                "solicitudDotacionRepository", solRepo);

                when(activoFijoRepository.existsByCatalogoBien_IdCatalogoAndMarcaBajaFalse(50)).thenReturn(false);
                when(solRepo.existsByCatalogoBien_IdCatalogoAndEstadoFlujoIn(50, List.of(1, 2, 3, 5, 6)))
                                .thenReturn(true);

                assertThrows(IllegalStateException.class, () -> catalogoActivoService.darBajaItemCatalogo(50, 1));
        }

        @Test
        void testRegistrarActivoIndividual_SinCodigo_EvitaColisionConLoopCode128() {
                ActivoFijoCreateDTO dto = ActivoFijoCreateDTO.builder()
                                .codigoPatrimonial(null)
                                .origenAdquisicion(1)
                                .estadoFisico(1)
                                .usuarioCustodio(10)
                                .estadoLegal(1)
                                .idAmbiente(1)
                                .idCatalogo(2)
                                .usuarioCreacion(1)
                                .build();

                Ambiente amb = new Ambiente();
                amb.setIdAmbiente(1);
                amb.setNombreAmbiente("Aula 101");

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(2);
                cat.setNombreBien("Escritorio");

                String primerCandidato = bo.gob.lapaz.geopatedu.inventario.util.CodigoPatrimonialGenerator
                                .generarCodigo15Digitos(11L);
                String segundoCandidato = bo.gob.lapaz.geopatedu.inventario.util.CodigoPatrimonialGenerator
                                .generarCodigo15Digitos(12L);

                when(ambienteRepository.findById(1)).thenReturn(Optional.of(amb));
                when(catalogoBienRepository.findById(2)).thenReturn(Optional.of(cat));
                when(activoFijoRepository.count()).thenReturn(10L);
                when(activoFijoRepository.existsByCodigoPatrimonial(primerCandidato)).thenReturn(true);
                when(activoFijoRepository.existsByCodigoPatrimonial(segundoCandidato)).thenReturn(false);
                when(resolutorCustodioService.resolverCustodioPorAmbiente(amb, 10)).thenReturn(10);
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(inv -> {
                        ActivoFijo a = inv.getArgument(0);
                        a.setIdActivo(999);
                        return a;
                });

                ActivoFijoDTO creado = catalogoActivoService.registrarActivoIndividual(dto);
                assertEquals(segundoCandidato, creado.getCodigoPatrimonial());
        }

        @Test
        void testGestionarActivoEnAula_DirectorTurnoTardeMismoEdificioReubicaBienDeTurnoManana_ActualizaAulaHistorialBitacoraYNotifica() {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(10);

                UnidadEducativa ueManana = new UnidadEducativa();
                ueManana.setIdUe(101);
                ueManana.setNombreColegio("U.E. Bolívar Mañana");
                ueManana.setSieInfraestructura(sie);
                ueManana.setUsuarioDirectorTitularActual(4);
                ueManana.setMarcaBaja(false);

                UnidadEducativa ueTarde = new UnidadEducativa();
                ueTarde.setIdUe(102);
                ueTarde.setNombreColegio("U.E. Bolívar Tarde");
                ueTarde.setSieInfraestructura(sie);
                ueTarde.setUsuarioDirectorTitularActual(15);
                ueTarde.setMarcaBaja(false);

                Ambiente aula101 = new Ambiente();
                aula101.setIdAmbiente(101);
                aula101.setNombreAmbiente("Aula 101");
                aula101.setTipoUso(2);
                aula101.setSieInfraestructura(sie);

                Ambiente aula102 = new Ambiente();
                aula102.setIdAmbiente(102);
                aula102.setNombreAmbiente("Aula 102");
                aula102.setTipoUso(2);
                aula102.setSieInfraestructura(sie);
                aula102.setMarcaBaja(false);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(77);
                activo.setCodigoPatrimonial("100000000000077");
                activo.setAmbiente(aula101);
                activo.setUsuarioCustodio(4); // Bajo custodia de Director Mañana
                activo.setEstadoFisico(1);
                activo.setEsOperativo(true);

                Usuario dirTarde = new Usuario();
                dirTarde.setIdUsuario(15);
                dirTarde.setRol(4);
                dirTarde.setNombres("Laura");
                dirTarde.setApellidos("Quispe");
                dirTarde.setUnidadEducativa(ueTarde);
                dirTarde.setMarcaBaja(false);

                GestionAulaDTO dto = GestionAulaDTO.builder()
                                .idUsuario(15)
                                .idAmbiente(102)
                                .observacion("Reubicación a laboratorio de ciencias")
                                .build();

                when(activoFijoRepository.findById(77)).thenReturn(Optional.of(activo));
                when(usuarioRepository.findById(15)).thenReturn(Optional.of(dirTarde));
                when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(15))
                                .thenReturn(Optional.of(ueTarde));
                when(ambienteRepository.findById(102)).thenReturn(Optional.of(aula102));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(unidadEducativaRepository
                                .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(10))
                                .thenReturn(List.of(ueManana, ueTarde));

                ActivoFijoDTO res = catalogoActivoService.gestionarActivoEnAula(77, dto);

                assertNotNull(res);
                assertEquals(aula102, activo.getAmbiente());
                assertEquals(4, activo.getUsuarioCustodio(),
                                "Al reubicar dentro del mismo edificio, debe conservarse el custodio patrimonial (4)");

                verify(historialMovimientoRepository).save(org.mockito.ArgumentMatchers.argThat(mov ->
                                Integer.valueOf(2).equals(mov.getTipoMovimiento())
                                                && Integer.valueOf(4).equals(mov.getEstadoMovimiento())
                                                && Boolean.FALSE.equals(mov.getEstaSellado())
                                                && mov.getObservaciones() != null
                                                && mov.getObservaciones().contains("Traslado interno: [Aula 101] -> [Aula 102]")));

                verify(bitacoraAuditoriaService).registrarEvento(org.mockito.ArgumentMatchers.argThat(b ->
                                "TRASLADO_AMBIENTE".equals(b.getAccion())
                                                && "activo_fijo".equals(b.getTablaAfectada())
                                                && Integer.valueOf(77).equals(b.getIdRegistroAfectado())));

                verify(notificacionService).crearNotificacion(org.mockito.ArgumentMatchers.argThat(n ->
                                Integer.valueOf(4).equals(n.getUsuarioDestino())
                                                && Integer.valueOf(4).equals(n.getRolDestino())));
                verify(notificacionService, org.mockito.Mockito.never()).crearNotificacion(
                                org.mockito.ArgumentMatchers.argThat(n -> Integer.valueOf(15).equals(n.getUsuarioDestino())));
        }

        @Test
        void testGestionarActivoEnAula_DirectorOtraInfraestructura_BloqueadoConSecurityException403() {
                SieInfraestructura sieEdificioA = new SieInfraestructura();
                sieEdificioA.setIdSieInfraestructura(10);

                SieInfraestructura sieEdificioB = new SieInfraestructura();
                sieEdificioB.setIdSieInfraestructura(99);

                UnidadEducativa ueOtroEdificio = new UnidadEducativa();
                ueOtroEdificio.setIdUe(999);
                ueOtroEdificio.setSieInfraestructura(sieEdificioB);
                ueOtroEdificio.setUsuarioDirectorTitularActual(88);
                ueOtroEdificio.setMarcaBaja(false);

                Ambiente aulaOrigen = new Ambiente();
                aulaOrigen.setIdAmbiente(101);
                aulaOrigen.setNombreAmbiente("Aula 101");
                aulaOrigen.setSieInfraestructura(sieEdificioA);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(78);
                activo.setCodigoPatrimonial("100000000000078");
                activo.setAmbiente(aulaOrigen);
                activo.setUsuarioCustodio(4);

                Usuario dirAjeno = new Usuario();
                dirAjeno.setIdUsuario(88);
                dirAjeno.setRol(4);
                dirAjeno.setUnidadEducativa(ueOtroEdificio);
                dirAjeno.setMarcaBaja(false);

                GestionAulaDTO dto = GestionAulaDTO.builder()
                                .idUsuario(88)
                                .idAmbiente(102)
                                .observacion("Intento IDOR desde otro edificio")
                                .build();

                when(activoFijoRepository.findById(78)).thenReturn(Optional.of(activo));
                when(usuarioRepository.findById(88)).thenReturn(Optional.of(dirAjeno));
                when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(88))
                                .thenReturn(Optional.of(ueOtroEdificio));

                SecurityException ex = assertThrows(SecurityException.class,
                                () -> catalogoActivoService.gestionarActivoEnAula(78, dto));
                assertTrue(ex.getMessage().contains("Acceso denegado"));
                verify(activoFijoRepository, org.mockito.Mockito.never()).save(any());
        }

        @Test
        void testListarPorUnidadEducativa_AulaCompartidaConCustodioIndividual_MuestraCustodioTitularYNoCoResponsables() {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(50);
                sie.setNombreEdificio("Edificio Prueba A");
                sie.setUeResponsable(null); // Sin responsable designado: antes caía en "Directores Co-responsables"

                UnidadEducativa ueTarde = new UnidadEducativa();
                ueTarde.setIdUe(202);
                ueTarde.setNombreColegio("Tarde Prueba A");
                ueTarde.setTurno(2);
                ueTarde.setSieInfraestructura(sie);
                ueTarde.setUsuarioDirectorTitularActual(9002);

                Usuario dirTarde = new Usuario();
                dirTarde.setIdUsuario(9002);
                dirTarde.setNombres("Lucía");
                dirTarde.setApellidos("Mamani");
                dirTarde.setCarnetIdentidad("8888882");
                dirTarde.setRol(4);
                dirTarde.setUnidadEducativa(ueTarde);

                Ambiente aula101 = new Ambiente();
                aula101.setIdAmbiente(301);
                aula101.setNombreAmbiente("Aula 101");
                aula101.setTipoUso(2); // Compartido
                aula101.setSieInfraestructura(sie);
                aula101.setUnidadEducativa(null);

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(1);
                cat.setNombreBien("Pupitre Unipersonal");
                cat.setCategoria(1);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(701);
                activo.setCodigoPatrimonial("100000000000701");
                activo.setAmbiente(aula101);
                activo.setCatalogoBien(cat);
                activo.setUsuarioCustodio(9002);
                activo.setEstadoFisico(1);
                activo.setEsOperativo(true);
                activo.setEstadoLegal(1);
                activo.setMarcaBaja(false);

                when(unidadEducativaRepository.findById(202)).thenReturn(Optional.of(ueTarde));
                when(activoFijoRepository.findActivosPorInfraestructuraConAmbiente(50))
                                .thenReturn(List.of(activo));
                when(usuarioRepository.findById(9002)).thenReturn(Optional.of(dirTarde));
                when(unidadEducativaRepository.findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(50))
                                .thenReturn(List.of(ueTarde));

                List<ActivoFijoDTO> res = catalogoActivoService.listarPorUnidadEducativa(202);

                assertEquals(1, res.size());
                ActivoFijoDTO dto = res.get(0);
                assertTrue(Boolean.TRUE.equals(dto.getEsAmbienteCompartido()));
                assertNotNull(dto.getDetalleCustodiaCompartida());
                assertTrue(dto.getDetalleCustodiaCompartida().contains("Custodio titular: Lucía Mamani"),
                                "Debe priorizar Custodio titular real: " + dto.getDetalleCustodiaCompartida());
                assertTrue(dto.getDetalleCustodiaCompartida().contains("Tarde Prueba A"));
                assertTrue(dto.getDetalleCustodiaCompartida().contains("8888882"));
                assertTrue(!dto.getDetalleCustodiaCompartida().contains("Directores Co-responsables"),
                                "No debe mostrar 'Directores Co-responsables' cuando el bien tiene custodio individual");
        }

        @Test
        void testListarPorUnidadEducativa_VisibilidadDiscriminadaPorRol_ExcluyeBajasADirectorYSecretaria_IncluyeParaUbmYDmeSinNpe() {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(60);
                sie.setNombreEdificio("Edificio Control Bajas");

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(301);
                ue.setNombreColegio("U.E. Control Bajas");
                ue.setTurno(1);
                ue.setSieInfraestructura(sie);
                ue.setUsuarioDirectorTitularActual(401);

                Ambiente aula = new Ambiente();
                aula.setIdAmbiente(401);
                aula.setNombreAmbiente("Aula 201");
                aula.setTipoUso(1);
                aula.setSieInfraestructura(sie);
                aula.setUnidadEducativa(ue);

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(1);
                cat.setNombreBien("Mesa Escolar");
                cat.setCategoria(1);

                ActivoFijo activoVigente = new ActivoFijo();
                activoVigente.setIdActivo(801);
                activoVigente.setCodigoPatrimonial("100000000000801");
                activoVigente.setAmbiente(aula);
                activoVigente.setCatalogoBien(cat);
                activoVigente.setUsuarioCustodio(401);
                activoVigente.setEstadoFisico(1);
                activoVigente.setEsOperativo(true);
                activoVigente.setEstadoLegal(1);
                activoVigente.setMarcaBaja(false);

                ActivoFijo activoDadoDeBaja = new ActivoFijo();
                activoDadoDeBaja.setIdActivo(802);
                activoDadoDeBaja.setCodigoPatrimonial("100000000000802");
                activoDadoDeBaja.setAmbiente(aula);
                activoDadoDeBaja.setCatalogoBien(cat);
                activoDadoDeBaja.setUsuarioCustodio(null); // Prueba tolerancia nula sin NPE
                activoDadoDeBaja.setEstadoFisico(4);
                activoDadoDeBaja.setEsOperativo(false);
                activoDadoDeBaja.setEstadoLegal(4);
                activoDadoDeBaja.setMarcaBaja(true);

                when(unidadEducativaRepository.findById(301)).thenReturn(Optional.of(ue));
                when(activoFijoRepository.findActivosPorInfraestructuraConAmbiente(60))
                                .thenReturn(List.of(activoVigente, activoDadoDeBaja));

                try {
                        // 1. Director (Rol 4) -> excluye activo dado de baja
                        org.springframework.mock.web.MockHttpServletRequest reqDir = new org.springframework.mock.web.MockHttpServletRequest();
                        reqDir.setAttribute(bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver.ATTR_ROL, 4);
                        org.springframework.web.context.request.RequestContextHolder
                                        .setRequestAttributes(new org.springframework.web.context.request.ServletRequestAttributes(reqDir));
                        List<ActivoFijoDTO> resDir = catalogoActivoService.listarPorUnidadEducativa(301);
                        assertEquals(1, resDir.size());
                        assertEquals(801, resDir.get(0).getIdActivo());

                        // 2. Secretaría (Rol 5) -> excluye activo dado de baja
                        org.springframework.mock.web.MockHttpServletRequest reqSec = new org.springframework.mock.web.MockHttpServletRequest();
                        reqSec.setAttribute(bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver.ATTR_ROL, 5);
                        org.springframework.web.context.request.RequestContextHolder
                                        .setRequestAttributes(new org.springframework.web.context.request.ServletRequestAttributes(reqSec));
                        List<ActivoFijoDTO> resSec = catalogoActivoService.listarPorUnidadEducativa(301);
                        assertEquals(1, resSec.size());
                        assertEquals(801, resSec.get(0).getIdActivo());

                        // 3. UBM (Rol 1) -> SÍ incluye activo dado de baja sin NPE y con etiqueta "Sin custodio (Dado de Baja)"
                        org.springframework.mock.web.MockHttpServletRequest reqUbm = new org.springframework.mock.web.MockHttpServletRequest();
                        reqUbm.setAttribute(bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver.ATTR_ROL, 1);
                        org.springframework.web.context.request.RequestContextHolder
                                        .setRequestAttributes(new org.springframework.web.context.request.ServletRequestAttributes(reqUbm));
                        List<ActivoFijoDTO> resUbm = catalogoActivoService.listarPorUnidadEducativa(301);
                        assertEquals(2, resUbm.size());
                        ActivoFijoDTO dtoBajaUbm = resUbm.stream().filter(d -> Integer.valueOf(802).equals(d.getIdActivo())).findFirst().orElseThrow();
                        assertEquals("Sin custodio (Dado de Baja)", dtoBajaUbm.getNombreCustodio());
                        org.junit.jupiter.api.Assertions.assertNull(dtoBajaUbm.getCiCustodio());
                        assertEquals(301, dtoBajaUbm.getIdUe());

                        // 4. DME (Rol 3) -> SÍ incluye activo dado de baja sin NPE
                        org.springframework.mock.web.MockHttpServletRequest reqDme = new org.springframework.mock.web.MockHttpServletRequest();
                        reqDme.setAttribute(bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver.ATTR_ROL, 3);
                        org.springframework.web.context.request.RequestContextHolder
                                        .setRequestAttributes(new org.springframework.web.context.request.ServletRequestAttributes(reqDme));
                        List<ActivoFijoDTO> resDme = catalogoActivoService.listarPorUnidadEducativa(301);
                        assertEquals(2, resDme.size());
                } finally {
                        org.springframework.web.context.request.RequestContextHolder.resetRequestAttributes();
                }
        }
}
