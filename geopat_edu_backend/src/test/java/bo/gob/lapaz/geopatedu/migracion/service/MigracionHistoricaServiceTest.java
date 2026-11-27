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

        private Usuario crearUsuarioActivo(Integer id, int rol, String codigoSie) {
                Usuario u = new Usuario();
                u.setIdUsuario(id);
                u.setRol(rol);
                u.setMarcaBaja(false);
                if (codigoSie != null) {
                        UnidadEducativa ue = new UnidadEducativa();
                        ue.setIdUe(100 + id);
                        ue.setCodigoSieAcademico(codigoSie);
                        u.setUnidadEducativa(ue);
                }
                return u;
        }

        @Test
        void testProcesarLoteHistorico_Success() {
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioActivo(1, 1, null)));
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

                when(codigoAntiguoActivoRepository.existsByTipoCodigoAndValorCodigoIgnoreCaseAndRegistroHistoricoActivo_RegistroHistoricoCustodio_EstadoLoteNot(901, "GAMLP-001", 5))
                                .thenReturn(false);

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

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioActivo(1, 1, null)));
                when(registroHistoricoCustodioRepository.save(any(RegistroHistoricoCustodio.class))).thenAnswer(i -> {
                        RegistroHistoricoCustodio c = i.getArgument(0);
                        c.setIdHistoricoCustodio(2);
                        return c;
                });

                when(codigoAntiguoActivoRepository.existsByTipoCodigoAndValorCodigoIgnoreCaseAndRegistroHistoricoActivo_RegistroHistoricoCustodio_EstadoLoteNot(901, "GAMLP-100", 5))
                                .thenReturn(false);
                when(codigoAntiguoActivoRepository.existsByTipoCodigoAndValorCodigoIgnoreCaseAndRegistroHistoricoActivo_RegistroHistoricoCustodio_EstadoLoteNot(901, "GAMLP-DUPLICADO", 5))
                                .thenReturn(true);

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
                ItemHistoricoCreateDTO itemA = ItemHistoricoCreateDTO.builder().descripcionOriginal("Bien A")
                                .codigosAntiguos(List.of(codA)).build();

                CodigoAntiguoDTO codB = CodigoAntiguoDTO.builder().tipoCodigo(901).valorCodigo("REPETIDO").build();
                ItemHistoricoCreateDTO itemB = ItemHistoricoCreateDTO.builder().descripcionOriginal("Bien B")
                                .codigosAntiguos(List.of(codB)).build();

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

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioActivo(1, 1, null)));
                when(registroHistoricoCustodioRepository.save(any(RegistroHistoricoCustodio.class)))
                                .thenAnswer(i -> i.getArgument(0));
                when(codigoAntiguoActivoRepository.existsByTipoCodigoAndValorCodigoIgnoreCaseAndRegistroHistoricoActivo_RegistroHistoricoCustodio_EstadoLoteNot(eq(901), eq("REPETIDO"), eq(5)))
                                .thenReturn(false);
                when(registroHistoricoActivoRepository.save(any(RegistroHistoricoActivo.class)))
                                .thenAnswer(i -> i.getArgument(0));

                ResumenCargaHistoricaDTO resumen = migracionHistoricaService.procesarLoteHistorico(lote);

                assertEquals(2, resumen.getTotalRecibidos());
                assertEquals(1, resumen.getTotalInsertados());
                assertEquals(1, resumen.getTotalDescartadosPorAnomalia()); // itemB descartado por estar repetido en el
                                                                           // mismo lote
        }

        @Test
        void testVincularConActivoOficial_Success() {
                RegistroHistoricoActivo historico = new RegistroHistoricoActivo();
                historico.setIdHistoricoActivo(10);
                historico.setDescripcionOriginal("Pupitre antiguo");

                ActivoFijo oficial = new ActivoFijo();
                oficial.setIdActivo(50);
                oficial.setCodigoPatrimonial("PAT-2026-00050");

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioActivo(1, 1, null)));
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

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioActivo(1, 1, null)));
                when(registroHistoricoActivoRepository.findById(10)).thenReturn(Optional.of(historico));
                when(activoFijoRepository.findById(50)).thenReturn(Optional.of(oficial));
                when(activoHistoricoRepository.existsByRegistroHistoricoActivo_IdHistoricoActivo(10)).thenReturn(true);

                VinculacionHistoricaCreateDTO dto = VinculacionHistoricaCreateDTO.builder()
                                .idHistoricoActivo(10)
                                .idActivo(50)
                                .usuarioEjecutor(1)
                                .build();

                assertThrows(IllegalArgumentException.class,
                                () -> migracionHistoricaService.vincularConActivoOficial(dto));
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

                when(codigoAntiguoActivoRepository.findByValorCodigoContainingIgnoreCase("GAMLP-123"))
                                .thenReturn(List.of(cod));
                when(codigoAntiguoActivoRepository.findByRegistroHistoricoActivo_IdHistoricoActivo(1))
                                .thenReturn(List.of(cod));
                when(activoHistoricoRepository.findByRegistroHistoricoActivo_IdHistoricoActivo(1))
                                .thenReturn(Optional.empty());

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
                when(codigoAntiguoActivoRepository.findByRegistroHistoricoActivo_IdHistoricoActivo(1))
                                .thenReturn(List.of());
                when(activoHistoricoRepository.findByRegistroHistoricoActivo_IdHistoricoActivo(1))
                                .thenReturn(Optional.empty());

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

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioActivo(1, 1, null)));
                when(registroHistoricoActivoRepository.findById(100)).thenReturn(Optional.of(regActivo));
                when(catalogoBienRepository.findById(2)).thenReturn(Optional.of(cat));
                when(ambienteRepository.findById(10)).thenReturn(Optional.of(ambCompartido));
                when(resolutorCustodioService.resolverCustodioPorAmbiente(ambCompartido, 99)).thenReturn(8); // Director
                                                                                                             // de UE
                                                                                                             // responsable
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
                verify(activoFijoRepository).save(org.mockito.ArgumentMatchers
                                .argThat(a -> Integer.valueOf(8).equals(a.getUsuarioCustodio()) &&
                                                a.getAmbiente().equals(ambCompartido)));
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
                cat.setNombreBien("Mesa");

                RegistroHistoricoCustodio lote = new RegistroHistoricoCustodio();
                lote.setIdHistoricoCustodio(5);
                lote.setCodigoSie("80730001");
                lote.setCentroEducativo("Colegio Copacabana");
                lote.setCiDirector("1234567");
                lote.setEstadoLote(3);

                RegistroHistoricoActivo reg1 = new RegistroHistoricoActivo();
                reg1.setIdHistoricoActivo(501);
                reg1.setDescripcionOriginal("Mesa histórica");
                reg1.setUbicacionOriginal("Aula Multiuso 101");

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioActivo(1, 1, null)));
                when(registroHistoricoCustodioRepository.findById(5)).thenReturn(Optional.of(lote));
                when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730001"))
                                .thenReturn(Optional.of(ue));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirTitular));
                when(ambienteRepository
                                .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByNombreAmbienteAsc(
                                                1))
                                .thenReturn(List.of(ambCompartido));
                when(registroHistoricoActivoRepository.findByRegistroHistoricoCustodio_IdHistoricoCustodio(5))
                                .thenReturn(List.of(reg1));
                when(catalogoBienRepository.findByMarcaBajaFalseOrderByNombreBienAsc()).thenReturn(List.of(cat));
                when(resolutorCustodioService.resolverCustodioPorAmbiente(eq(ambCompartido), eq(4))).thenReturn(8); // Director
                                                                                                                    // responsable
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(registroHistoricoCustodioRepository.save(any(RegistroHistoricoCustodio.class)))
                                .thenAnswer(i -> i.getArgument(0));

                ResumenCargaHistoricaDTO res = migracionHistoricaService.darVistoBuenoUbmLote(5, 1);

                assertNotNull(res);
                verify(activoFijoRepository, org.mockito.Mockito.atLeastOnce()).save(org.mockito.ArgumentMatchers
                                .argThat(a -> Integer.valueOf(8).equals(a.getUsuarioCustodio())));
        }

        @Test
        void testDarVistoBuenoUbmLote_CreaHistorialMovimientoTipo1YBitacoraLegible() {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(3);

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(12);
                ue.setCodigoSieAcademico("80730012");
                ue.setNombreColegio("U.E. Ayacucho");
                ue.setSieInfraestructura(sie);
                ue.setUsuarioDirectorTitularActual(44);
                ue.setMarcaBaja(false);

                Usuario dir = new Usuario();
                dir.setIdUsuario(44);
                dir.setRol(4);
                dir.setMarcaBaja(false);

                Ambiente amb = new Ambiente();
                amb.setIdAmbiente(30);
                amb.setNombreAmbiente("Aula 201");
                amb.setTipoUso(1);
                amb.setUnidadEducativa(ue);
                amb.setSieInfraestructura(sie);

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(1);
                cat.setCodigoClasificador("43110");
                cat.setNombreBien("Pupitre");

                RegistroHistoricoCustodio lote = new RegistroHistoricoCustodio();
                lote.setIdHistoricoCustodio(77);
                lote.setCodigoSie("80730012");
                lote.setCentroEducativo("U.E. Ayacucho");
                lote.setEstadoLote(3);

                RegistroHistoricoActivo reg = new RegistroHistoricoActivo();
                reg.setIdHistoricoActivo(7701);
                reg.setDescripcionOriginal("Pupitre antiguo");
                reg.setUbicacionOriginal("Aula 201");
                reg.setEstadoOriginal("BUENO");

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioActivo(1, 1, null)));
                when(registroHistoricoCustodioRepository.findById(77)).thenReturn(Optional.of(lote));
                when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730012"))
                                .thenReturn(Optional.of(ue));
                when(usuarioRepository.findById(44)).thenReturn(Optional.of(dir));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(12), any()))
                                .thenReturn(false);
                when(ambienteRepository
                                .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByNombreAmbienteAsc(
                                                3))
                                .thenReturn(List.of(amb));
                when(registroHistoricoActivoRepository.findByRegistroHistoricoCustodio_IdHistoricoCustodio(77))
                                .thenReturn(List.of(reg));
                when(catalogoBienRepository.findByMarcaBajaFalseOrderByNombreBienAsc()).thenReturn(List.of(cat));
                when(resolutorCustodioService.resolverCustodioPorAmbiente(amb, 44)).thenReturn(44);
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> {
                        ActivoFijo a = i.getArgument(0);
                        a.setIdActivo(900);
                        return a;
                });
                when(registroHistoricoCustodioRepository.save(any(RegistroHistoricoCustodio.class)))
                                .thenAnswer(i -> i.getArgument(0));

                ResumenCargaHistoricaDTO res = migracionHistoricaService.darVistoBuenoUbmLote(77, 1);

                assertEquals(4, res.getEstadoLote());
                verify(historialMovimientoRepository).save(org.mockito.ArgumentMatchers
                                .argThat(m -> Integer.valueOf(1).equals(m.getTipoMovimiento())
                                                && Integer.valueOf(4).equals(m.getEstadoMovimiento())
                                                && Boolean.FALSE.equals(m.getEstaSellado())
                                                && "MIGRACION-LOTE-77".equals(m.getNroResolucionRespaldo())
                                                && amb.equals(m.getAmbienteDestino())));
                verify(bitacoraAuditoriaService).registrarEvento(org.mockito.ArgumentMatchers
                                .argThat(b -> "HOMOLOGACION_OFICIAL_UBM_LOTE".equals(b.getAccionRealizada())
                                                && "registro_historico_custodio".equals(b.getTablaAfectada())
                                                && b.getDetalleCambio().contains("80730012")));
        }

        @Test
        void testDarVistoBuenoUbmLote_SinAmbienteValidoEnEdificio_RechazaConErrorClaro() {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(3);

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(12);
                ue.setCodigoSieAcademico("80730012");
                ue.setNombreColegio("U.E. Ayacucho");
                ue.setSieInfraestructura(sie);
                ue.setUsuarioDirectorTitularActual(44);
                ue.setMarcaBaja(false);

                Usuario dir = new Usuario();
                dir.setIdUsuario(44);
                dir.setRol(4);
                dir.setMarcaBaja(false);

                Ambiente amb = new Ambiente();
                amb.setIdAmbiente(30);
                amb.setNombreAmbiente("Aula 201");
                amb.setTipoUso(1);
                amb.setUnidadEducativa(ue);

                RegistroHistoricoCustodio lote = new RegistroHistoricoCustodio();
                lote.setIdHistoricoCustodio(78);
                lote.setCodigoSie("80730012");
                lote.setEstadoLote(3);

                RegistroHistoricoActivo reg = new RegistroHistoricoActivo();
                reg.setIdHistoricoActivo(7801);
                reg.setDescripcionOriginal("Pizarra Antigua");
                reg.setUbicacionOriginal("Aula Inexistente 999");

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioActivo(1, 1, null)));
                when(registroHistoricoCustodioRepository.findById(78)).thenReturn(Optional.of(lote));
                when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730012"))
                                .thenReturn(Optional.of(ue));
                when(usuarioRepository.findById(44)).thenReturn(Optional.of(dir));
                when(ambienteRepository
                                .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByNombreAmbienteAsc(
                                                3))
                                .thenReturn(List.of(amb));
                when(registroHistoricoActivoRepository.findByRegistroHistoricoCustodio_IdHistoricoCustodio(78))
                                .thenReturn(List.of(reg));

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> migracionHistoricaService.darVistoBuenoUbmLote(78, 1));
                org.junit.jupiter.api.Assertions.assertTrue(ex.getMessage().contains("Aula Inexistente 999"));
        }

        @Test
        void testDarVistoBuenoUbmLote_ConRelevoAbierto_BloqueaConIllegalStateException() {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(3);

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(12);
                ue.setCodigoSieAcademico("80730012");
                ue.setNombreColegio("U.E. Ayacucho");
                ue.setSieInfraestructura(sie);
                ue.setUsuarioDirectorTitularActual(44);
                ue.setMarcaBaja(false);

                Usuario dir = new Usuario();
                dir.setIdUsuario(44);
                dir.setRol(4);
                dir.setMarcaBaja(false);

                RegistroHistoricoCustodio lote = new RegistroHistoricoCustodio();
                lote.setIdHistoricoCustodio(79);
                lote.setCodigoSie("80730012");
                lote.setEstadoLote(3);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioActivo(1, 1, null)));
                when(registroHistoricoCustodioRepository.findById(79)).thenReturn(Optional.of(lote));
                when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730012"))
                                .thenReturn(Optional.of(ue));
                when(usuarioRepository.findById(44)).thenReturn(Optional.of(dir));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(12), any()))
                                .thenReturn(true);

                IllegalStateException ex = assertThrows(IllegalStateException.class,
                                () -> migracionHistoricaService.darVistoBuenoUbmLote(79, 1));
                org.junit.jupiter.api.Assertions.assertTrue(ex.getMessage().contains("Relevo de Custodia abierto"));
        }

        @Test
        void testObservarLoteDirector_CambiaEstadoA2YRegistraBitacora() {
                RegistroHistoricoCustodio lote = new RegistroHistoricoCustodio();
                lote.setIdHistoricoCustodio(80);
                lote.setCodigoSie("80730012");
                lote.setCentroEducativo("U.E. Ayacucho");
                lote.setUsuarioRegistro(5);
                lote.setEstadoLote(1);

                when(usuarioRepository.findById(44)).thenReturn(Optional.of(crearUsuarioActivo(44, 4, "80730012")));
                when(registroHistoricoCustodioRepository.findById(80)).thenReturn(Optional.of(lote));
                when(registroHistoricoCustodioRepository.save(any(RegistroHistoricoCustodio.class)))
                                .thenAnswer(i -> i.getArgument(0));
                when(registroHistoricoActivoRepository.findByRegistroHistoricoCustodio_IdHistoricoCustodio(80))
                                .thenReturn(List.of());

                ResumenCargaHistoricaDTO res = migracionHistoricaService.observarLoteDirector(80, 44,
                                "Falta asignar aulas");

                assertEquals(2, res.getEstadoLote());
                verify(bitacoraAuditoriaService).registrarEvento(org.mockito.ArgumentMatchers
                                .argThat(b -> "OBSERVACION_DIRECTOR_MIGRACION".equals(b.getAccionRealizada())
                                                && "registro_historico_custodio".equals(b.getTablaAfectada())
                                                && b.getDetalleCambio().contains("Falta asignar aulas")));
        }

        @Test
        void testProcesarLoteHistorico_MultiplesFilasSinCodigoAntiguo_NoSeDescartanComoDuplicadas() {
                ItemHistoricoCreateDTO item1 = ItemHistoricoCreateDTO.builder()
                                .descripcionOriginal("Silla escolar sin placa A")
                                .codigosAntiguos(List.of())
                                .build();
                ItemHistoricoCreateDTO item2 = ItemHistoricoCreateDTO.builder()
                                .descripcionOriginal("Silla escolar sin placa B")
                                .codigosAntiguos(List.of(CodigoAntiguoDTO.builder().tipoCodigo(4)
                                                .valorCodigo("SIN_CODIGO").build()))
                                .build();
                ItemHistoricoCreateDTO item3 = ItemHistoricoCreateDTO.builder()
                                .descripcionOriginal("Silla escolar sin placa C")
                                .codigosAntiguos(List.of(CodigoAntiguoDTO.builder().tipoCodigo(4)
                                                .valorCodigo("SIN_CODIGO").build()))
                                .build();

                LoteHistoricoCreateDTO lote = LoteHistoricoCreateDTO.builder()
                                .usuarioRegistro(5)
                                .macrodistrito("Centro")
                                .codigoSie("80730012")
                                .centroEducativo("U.E. Ayacucho")
                                .turno("Mañana")
                                .nombreDirector("Director Prueba")
                                .ciDirector("4444444")
                                .fechaDocumentoOriginal(LocalDateTime.now())
                                .activos(List.of(item1, item2, item3))
                                .build();

                when(usuarioRepository.findById(5)).thenReturn(Optional.of(crearUsuarioActivo(5, 5, "80730012")));
                when(registroHistoricoCustodioRepository.save(any(RegistroHistoricoCustodio.class))).thenAnswer(i -> {
                        RegistroHistoricoCustodio c = i.getArgument(0);
                        c.setIdHistoricoCustodio(81);
                        return c;
                });
                when(registroHistoricoActivoRepository.save(any(RegistroHistoricoActivo.class)))
                                .thenAnswer(i -> i.getArgument(0));

                ResumenCargaHistoricaDTO resumen = migracionHistoricaService.procesarLoteHistorico(lote);

                assertEquals(3, resumen.getTotalRecibidos());
                assertEquals(3, resumen.getTotalInsertados());
                assertEquals(0, resumen.getTotalDescartadosPorAnomalia());
        }

        @Test
        void testProcesarLoteHistorico_CamposCabeceraNulosOLoteVacio_Rechaza400() {
                LoteHistoricoCreateDTO sinSie = LoteHistoricoCreateDTO.builder()
                                .usuarioRegistro(1)
                                .codigoSie(null)
                                .centroEducativo("Colegio")
                                .macrodistrito("Centro")
                                .turno("Mañana")
                                .nombreDirector("Dir")
                                .ciDirector("123")
                                .activos(List.of(ItemHistoricoCreateDTO.builder().descripcionOriginal("Mesa").build()))
                                .build();
                assertThrows(IllegalArgumentException.class,
                                () -> migracionHistoricaService.procesarLoteHistorico(sinSie));

                LoteHistoricoCreateDTO sinActivos = LoteHistoricoCreateDTO.builder()
                                .usuarioRegistro(1)
                                .codigoSie("80730012")
                                .centroEducativo("Colegio")
                                .macrodistrito("Centro")
                                .turno("Mañana")
                                .nombreDirector("Dir")
                                .ciDirector("123")
                                .activos(List.of())
                                .build();
                assertThrows(IllegalArgumentException.class,
                                () -> migracionHistoricaService.procesarLoteHistorico(sinActivos));
        }

        @Test
        void testDarVistoBuenoDirector_RolSecretariaODirectorAjeno_Rechaza403() {
                RegistroHistoricoCustodio lote = new RegistroHistoricoCustodio();
                lote.setIdHistoricoCustodio(90);
                lote.setCodigoSie("80730012");
                lote.setEstadoLote(1);

                when(registroHistoricoCustodioRepository.findById(90)).thenReturn(Optional.of(lote));
                when(usuarioRepository.findById(5)).thenReturn(Optional.of(crearUsuarioActivo(5, 5, "80730012")));
                when(usuarioRepository.findById(49)).thenReturn(Optional.of(crearUsuarioActivo(49, 4, "80739999")));

                assertThrows(SecurityException.class, () -> migracionHistoricaService.darVistoBuenoDirector(90, 5));
                assertThrows(SecurityException.class, () -> migracionHistoricaService.darVistoBuenoDirector(90, 49));
        }

        @Test
        void testDarVistoBuenoUbmLote_EstadoDistintoDe3ORolNoUbm_Rechaza() {
                RegistroHistoricoCustodio loteEnEstado1 = new RegistroHistoricoCustodio();
                loteEnEstado1.setIdHistoricoCustodio(91);
                loteEnEstado1.setCodigoSie("80730012");
                loteEnEstado1.setEstadoLote(1);

                when(usuarioRepository.findById(5)).thenReturn(Optional.of(crearUsuarioActivo(5, 5, "80730012")));
                assertThrows(SecurityException.class, () -> migracionHistoricaService.darVistoBuenoUbmLote(91, 5));

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioActivo(1, 1, null)));
                when(registroHistoricoCustodioRepository.findById(91)).thenReturn(Optional.of(loteEnEstado1));
                assertThrows(IllegalStateException.class, () -> migracionHistoricaService.darVistoBuenoUbmLote(91, 1));
        }

        @Test
        void testDarVistoBuenoUbmLote_SinCoincidenciaEnCatalogo_RechazaSinFallbackSilencioso() {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(3);

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(12);
                ue.setCodigoSieAcademico("80730012");
                ue.setNombreColegio("U.E. Ayacucho");
                ue.setSieInfraestructura(sie);
                ue.setUsuarioDirectorTitularActual(44);
                ue.setMarcaBaja(false);

                Ambiente amb = new Ambiente();
                amb.setIdAmbiente(30);
                amb.setNombreAmbiente("Aula 201");
                amb.setTipoUso(1);
                amb.setUnidadEducativa(ue);

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(1);
                cat.setCodigoClasificador("43110");
                cat.setNombreBien("Pupitre");

                RegistroHistoricoCustodio lote = new RegistroHistoricoCustodio();
                lote.setIdHistoricoCustodio(92);
                lote.setCodigoSie("80730012");
                lote.setEstadoLote(3);

                RegistroHistoricoActivo reg = new RegistroHistoricoActivo();
                reg.setIdHistoricoActivo(9201);
                reg.setDescripcionOriginal("Objeto Desconocido XYZ");
                reg.setUbicacionOriginal("Aula 201");

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioActivo(1, 1, null)));
                when(usuarioRepository.findById(44)).thenReturn(Optional.of(crearUsuarioActivo(44, 4, "80730012")));
                when(registroHistoricoCustodioRepository.findById(92)).thenReturn(Optional.of(lote));
                when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730012"))
                                .thenReturn(Optional.of(ue));
                when(ambienteRepository
                                .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByNombreAmbienteAsc(
                                                3))
                                .thenReturn(List.of(amb));
                when(registroHistoricoActivoRepository.findByRegistroHistoricoCustodio_IdHistoricoCustodio(92))
                                .thenReturn(List.of(reg));
                when(catalogoBienRepository.findByMarcaBajaFalseOrderByNombreBienAsc()).thenReturn(List.of(cat));

                assertThrows(IllegalArgumentException.class,
                                () -> migracionHistoricaService.darVistoBuenoUbmLote(92, 1));
        }

        @Test
        void testActualizarItemsLote_ItemDeOtroLote_BloqueaCrossLote403() {
                RegistroHistoricoCustodio lote1 = new RegistroHistoricoCustodio();
                lote1.setIdHistoricoCustodio(10);
                lote1.setCodigoSie("80730012");
                lote1.setEstadoLote(1);

                RegistroHistoricoCustodio lote2 = new RegistroHistoricoCustodio();
                lote2.setIdHistoricoCustodio(20);
                lote2.setCodigoSie("80739999");

                RegistroHistoricoActivo itemDeOtroLote = new RegistroHistoricoActivo();
                itemDeOtroLote.setIdHistoricoActivo(500);
                itemDeOtroLote.setRegistroHistoricoCustodio(lote2);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioActivo(1, 1, null)));
                when(registroHistoricoCustodioRepository.findById(10)).thenReturn(Optional.of(lote1));
                when(registroHistoricoActivoRepository.findById(500)).thenReturn(Optional.of(itemDeOtroLote));

                RegistroHistoricoActivoDTO dtoItem = RegistroHistoricoActivoDTO.builder()
                                .idHistoricoActivo(500)
                                .descripcionOriginal("Intento cross-lote")
                                .build();

                assertThrows(SecurityException.class,
                                () -> migracionHistoricaService.actualizarItemsLote(10, List.of(dtoItem), 1));
        }

        @Test
        void testListarTodosLotes_AntiIdorPorRol() {
                RegistroHistoricoCustodio loteA = new RegistroHistoricoCustodio();
                loteA.setIdHistoricoCustodio(1);
                loteA.setCodigoSie("80730001");
                RegistroHistoricoCustodio loteB = new RegistroHistoricoCustodio();
                loteB.setIdHistoricoCustodio(2);
                loteB.setCodigoSie("80730002");

                when(usuarioRepository.findById(4)).thenReturn(Optional.of(crearUsuarioActivo(4, 4, "80730001")));
                when(usuarioRepository.findById(6)).thenReturn(Optional.of(crearUsuarioActivo(6, 6, "80730001")));
                when(registroHistoricoCustodioRepository.findAllByOrderByFechaCargaSistemaDesc())
                                .thenReturn(List.of(loteA, loteB));
                when(registroHistoricoActivoRepository.findByRegistroHistoricoCustodio_IdHistoricoCustodio(1))
                                .thenReturn(List.of());

                List<ResumenCargaHistoricaDTO> propios = migracionHistoricaService.listarTodosLotes(4);
                assertEquals(1, propios.size());
                assertEquals("80730001", propios.get(0).getCodigoSie());

                assertThrows(SecurityException.class, () -> migracionHistoricaService.listarTodosLotes(6));
        }

        @Test
        void testProcesarLoteHistorico_TodosDuplicadosCeroActivosValidos_Lanza400SinPersistirCabecera() {
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioActivo(1, 1, null)));
                when(codigoAntiguoActivoRepository
                                .existsByTipoCodigoAndValorCodigoIgnoreCaseAndRegistroHistoricoActivo_RegistroHistoricoCustodio_EstadoLoteNot(
                                                1, "SISPAM-DUP-1", 5))
                                .thenReturn(true);

                CodigoAntiguoDTO codDup = CodigoAntiguoDTO.builder().tipoCodigo(1).valorCodigo("SISPAM-DUP-1").build();
                ItemHistoricoCreateDTO itemDup = ItemHistoricoCreateDTO.builder()
                                .descripcionOriginal("Pupitre repetido")
                                .codigosAntiguos(List.of(codDup))
                                .build();

                LoteHistoricoCreateDTO lote = LoteHistoricoCreateDTO.builder()
                                .usuarioRegistro(1)
                                .macrodistrito("San Antonio")
                                .codigoSie("80730091")
                                .centroEducativo("U.E. Copacabana")
                                .turno("Mañana")
                                .nombreDirector("Víctor Morales")
                                .ciDirector("4000004")
                                .fechaDocumentoOriginal(LocalDateTime.now())
                                .activos(List.of(itemDup))
                                .build();

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> migracionHistoricaService.procesarLoteHistorico(lote));
                org.junit.jupiter.api.Assertions.assertTrue(
                                ex.getMessage().contains("No hay activos nuevos para registrar"));
                org.mockito.Mockito.verify(registroHistoricoCustodioRepository, org.mockito.Mockito.never()).save(any());
        }

        @Test
        void testActualizarItemsLote_UbmMapeaCatalogoEnEstado3YConsolidaExitosamente() {
                RegistroHistoricoCustodio lote3 = new RegistroHistoricoCustodio();
                lote3.setIdHistoricoCustodio(30);
                lote3.setCodigoSie("80730091");
                lote3.setCentroEducativo("U.E. Copacabana");
                lote3.setEstadoLote(3);

                RegistroHistoricoActivo item = new RegistroHistoricoActivo();
                item.setIdHistoricoActivo(301);
                item.setRegistroHistoricoCustodio(lote3);
                item.setDescripcionOriginal("Mobiliario escolar genérico");
                item.setUbicacionOriginal("Aula 1A");
                item.setEstadoOriginal("BUENO");

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(15);
                cat.setNombreBien("Pupitre Unipersonal Escolar");
                cat.setCodigoClasificador("43110");
                cat.setMarcaBaja(false);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioActivo(1, 1, null)));
                when(registroHistoricoCustodioRepository.findById(30)).thenReturn(Optional.of(lote3));
                when(registroHistoricoActivoRepository.findById(301)).thenReturn(Optional.of(item));
                when(catalogoBienRepository.findById(15)).thenReturn(Optional.of(cat));
                when(catalogoBienRepository.findByMarcaBajaFalseOrderByNombreBienAsc()).thenReturn(List.of(cat));
                when(registroHistoricoActivoRepository.findByRegistroHistoricoCustodio_IdHistoricoCustodio(30))
                                .thenReturn(List.of(item));
                when(codigoAntiguoActivoRepository.findByRegistroHistoricoActivo_IdHistoricoActivo(301))
                                .thenReturn(List.of());
                when(activoHistoricoRepository.findByRegistroHistoricoActivo_IdHistoricoActivo(301))
                                .thenReturn(Optional.empty());

                RegistroHistoricoActivoDTO dtoEdit = RegistroHistoricoActivoDTO.builder()
                                .idHistoricoActivo(301)
                                .descripcionOriginal("Mobiliario escolar genérico")
                                .ubicacionOriginal("Aula 1A")
                                .estadoOriginal("BUENO")
                                .idCatalogoCoincidente(15)
                                .build();

                List<RegistroHistoricoActivoDTO> resultado = migracionHistoricaService.actualizarItemsLote(30, List.of(dtoEdit), 1);

                assertEquals(1, resultado.size());
                assertEquals(15, resultado.get(0).getIdCatalogoCoincidente());
                assertEquals(Boolean.FALSE, resultado.get(0).getSinCatalogoMatch());
                org.junit.jupiter.api.Assertions.assertTrue(item.getObservacionesExcel().contains("Clasificador: 43110"));
        }

        @Test
        void testRechazarLoteUbm_RequiereRol1YMotivo_LiberaCodigosAntiguosParaNuevoLote() {
                RegistroHistoricoCustodio lote3 = new RegistroHistoricoCustodio();
                lote3.setIdHistoricoCustodio(2);
                lote3.setCodigoSie("80730091");
                lote3.setCentroEducativo("U.E. Copacabana");
                lote3.setEstadoLote(3);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioActivo(1, 1, null)));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(crearUsuarioActivo(4, 4, "80730091")));
                when(registroHistoricoCustodioRepository.findById(2)).thenReturn(Optional.of(lote3));
                when(registroHistoricoCustodioRepository.save(any(RegistroHistoricoCustodio.class)))
                                .thenAnswer(i -> i.getArgument(0));
                when(registroHistoricoActivoRepository.findByRegistroHistoricoCustodio_IdHistoricoCustodio(2))
                                .thenReturn(List.of());

                // Rol 4 rechazado con SecurityException (403)
                assertThrows(SecurityException.class,
                                () -> migracionHistoricaService.rechazarLoteUbm(2, 4, "Intento no autorizado"));

                // Motivo vacío rechazado con IllegalArgumentException (400)
                assertThrows(IllegalArgumentException.class,
                                () -> migracionHistoricaService.rechazarLoteUbm(2, 1, "   "));

                // UBM rechaza y anula el lote -> estado 5
                ResumenCargaHistoricaDTO resRechazo = migracionHistoricaService.rechazarLoteUbm(2, 1, "Planilla con errores de catálogo");
                assertEquals(5, resRechazo.getEstadoLote());
                verify(bitacoraAuditoriaService).registrarEvento(any(BitacoraCreateDTO.class));

                // Al quedar estado 5, la consulta excluyendo estado 5 retorna false y permite recargar el mismo código
                when(codigoAntiguoActivoRepository
                                .existsByTipoCodigoAndValorCodigoIgnoreCaseAndRegistroHistoricoActivo_RegistroHistoricoCustodio_EstadoLoteNot(
                                                1, "SISPAM-LIBERADO", 5))
                                .thenReturn(false);
                when(registroHistoricoActivoRepository.save(any(RegistroHistoricoActivo.class)))
                                .thenAnswer(i -> i.getArgument(0));

                LoteHistoricoCreateDTO nuevoLote = LoteHistoricoCreateDTO.builder()
                                .usuarioRegistro(1)
                                .macrodistrito("San Antonio")
                                .codigoSie("80730091")
                                .centroEducativo("U.E. Copacabana")
                                .turno("Mañana")
                                .nombreDirector("Víctor Morales")
                                .ciDirector("4000004")
                                .fechaDocumentoOriginal(LocalDateTime.now())
                                .activos(List.of(ItemHistoricoCreateDTO.builder()
                                                .descripcionOriginal("Pupitre corregido")
                                                .codigosAntiguos(List.of(CodigoAntiguoDTO.builder()
                                                                .tipoCodigo(1).valorCodigo("SISPAM-LIBERADO").build()))
                                                .build()))
                                .build();

                ResumenCargaHistoricaDTO recargado = migracionHistoricaService.procesarLoteHistorico(nuevoLote);
                assertEquals(1, recargado.getTotalInsertados());
        }

        @Test
        void testDarVistoBuenoUbmLote_ItemSinCatalogo_Lanza400ConDescripcionYCodigo() {
                SieInfraestructura infra = new SieInfraestructura();
                infra.setIdSieInfraestructura(10);

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(1);
                ue.setCodigoSieAcademico("80730091");
                ue.setNombreColegio("U.E. Copacabana");
                ue.setUsuarioDirectorTitularActual(4);
                ue.setSieInfraestructura(infra);

                Ambiente aula = new Ambiente();
                aula.setIdAmbiente(100);
                aula.setNombreAmbiente("Aula 1A");
                aula.setTipoUso(1);
                aula.setUnidadEducativa(ue);

                RegistroHistoricoCustodio lote3 = new RegistroHistoricoCustodio();
                lote3.setIdHistoricoCustodio(40);
                lote3.setCodigoSie("80730091");
                lote3.setCentroEducativo("U.E. Copacabana");
                lote3.setEstadoLote(3);

                RegistroHistoricoActivo itemSinCat = new RegistroHistoricoActivo();
                itemSinCat.setIdHistoricoActivo(401);
                itemSinCat.setRegistroHistoricoCustodio(lote3);
                itemSinCat.setDescripcionOriginal("Objeto raro inexistente");
                itemSinCat.setUbicacionOriginal("Aula 1A");
                itemSinCat.setEstadoOriginal("BUENO");

                CodigoAntiguoActivo codItem = new CodigoAntiguoActivo();
                codItem.setTipoCodigo(1);
                codItem.setValorCodigo("SISPAM-X99");

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioActivo(1, 1, null)));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(crearUsuarioActivo(4, 4, "80730091")));
                when(registroHistoricoCustodioRepository.findById(40)).thenReturn(Optional.of(lote3));
                when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730091"))
                                .thenReturn(Optional.of(ue));
                when(ambienteRepository.findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByNombreAmbienteAsc(10))
                                .thenReturn(List.of(aula));
                when(registroHistoricoActivoRepository.findByRegistroHistoricoCustodio_IdHistoricoCustodio(40))
                                .thenReturn(List.of(itemSinCat));
                when(activoHistoricoRepository.existsByRegistroHistoricoActivo_IdHistoricoActivo(401)).thenReturn(false);
                when(catalogoBienRepository.findByMarcaBajaFalseOrderByNombreBienAsc()).thenReturn(List.of());
                when(codigoAntiguoActivoRepository.findByRegistroHistoricoActivo_IdHistoricoActivo(401))
                                .thenReturn(List.of(codItem));

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> migracionHistoricaService.darVistoBuenoUbmLote(40, 1));
                org.junit.jupiter.api.Assertions.assertTrue(ex.getMessage().contains("Objeto raro inexistente"));
                org.junit.jupiter.api.Assertions.assertTrue(ex.getMessage().contains("SISPAM-X99"));
        }
}
