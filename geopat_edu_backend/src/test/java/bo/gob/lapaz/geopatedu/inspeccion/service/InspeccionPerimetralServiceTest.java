package bo.gob.lapaz.geopatedu.inspeccion.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inspeccion.dto.DiscrepanciasUbicacionResponseDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.EscaneoLibreRequestDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.EscaneoLibreResponseDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.RegistrarInspeccionAmbienteRequestDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.ResultadoInspeccionAmbienteDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.ResumenInspeccionUeDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.ValidarUbicacionRequestDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.ValidarUbicacionResponseDTO;
import bo.gob.lapaz.geopatedu.inspeccion.entity.VerificacionPerimetral;
import bo.gob.lapaz.geopatedu.inspeccion.repository.VerificacionPerimetralRepository;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.repository.ConceptoRepository;
import bo.gob.lapaz.geopatedu.parametros.repository.NotificacionRepository;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
class InspeccionPerimetralServiceTest {

        @Mock
        private VerificacionPerimetralRepository verificacionRepository;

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
        private RelevoCustodiaRepository relevoCustodiaRepository;

        @Mock
        private ConceptoRepository conceptoRepository;

        @Mock
        private NotificacionService notificacionService;

        @Mock
        private NotificacionRepository notificacionRepository;

        @InjectMocks
        private InspeccionPerimetralServiceImpl service;

        private SieInfraestructura predio1;
        private UnidadEducativa ue1;
        private Ambiente aula101;
        private Ambiente aula102;
        private ActivoFijo activoAula101A;
        private ActivoFijo activoAula101B;
        private ActivoFijo activoAula102;
        private Usuario adminUbm;
        private Usuario directorDme;
        private Usuario directorTitularUe1;

        private static final String WKT_PREDIO_1 = "POLYGON((-68.1200 -16.4950, -68.1180 -16.4950, -68.1180 -16.4965, -68.1200 -16.4965, -68.1200 -16.4950))";

        @BeforeEach
        void setUp() {
                predio1 = new SieInfraestructura();
                predio1.setIdSieInfraestructura(1);
                predio1.setCodigoSieInfraestructura("80730001");
                predio1.setNombreEdificio("Unidad Educativa Copacabana");
                predio1.setAreaPoligonoGps(WKT_PREDIO_1);

                ue1 = new UnidadEducativa();
                ue1.setIdUe(1);
                ue1.setNombreColegio("U.E. Copacabana \"C\"");
                ue1.setSieInfraestructura(predio1);

                aula101 = new Ambiente();
                aula101.setIdAmbiente(10);
                aula101.setNombreAmbiente("Aula 101");
                aula101.setTipoUso(2);
                aula101.setSieInfraestructura(predio1);
                aula101.setUnidadEducativa(ue1);

                aula102 = new Ambiente();
                aula102.setIdAmbiente(20);
                aula102.setNombreAmbiente("Aula 102");
                aula102.setTipoUso(2);
                aula102.setSieInfraestructura(predio1);
                aula102.setUnidadEducativa(ue1);

                CatalogoBien pupitre = new CatalogoBien();
                pupitre.setIdCatalogo(1);
                pupitre.setNombreBien("Pupitre Unipersonal Metálico");
                pupitre.setCategoria(1);

                activoAula101A = new ActivoFijo();
                activoAula101A.setIdActivo(101);
                activoAula101A.setCodigoPatrimonial("100000000000017");
                activoAula101A.setAmbiente(aula101);
                activoAula101A.setCatalogoBien(pupitre);
                activoAula101A.setEstadoFisico(1);
                activoAula101A.setEsOperativo(true);
                activoAula101A.setEstadoLegal(1);
                activoAula101A.setMarcaBaja(false);

                activoAula101B = new ActivoFijo();
                activoAula101B.setIdActivo(102);
                activoAula101B.setCodigoPatrimonial("100000000000025");
                activoAula101B.setAmbiente(aula101);
                activoAula101B.setCatalogoBien(pupitre);
                activoAula101B.setEstadoFisico(1);
                activoAula101B.setEsOperativo(true);
                activoAula101B.setEstadoLegal(1);
                activoAula101B.setMarcaBaja(false);

                activoAula102 = new ActivoFijo();
                activoAula102.setIdActivo(103);
                activoAula102.setCodigoPatrimonial("100000000000033");
                activoAula102.setAmbiente(aula102);
                activoAula102.setCatalogoBien(pupitre);
                activoAula102.setEstadoFisico(1);
                activoAula102.setEsOperativo(true);
                activoAula102.setEstadoLegal(1);
                activoAula102.setMarcaBaja(false);

                adminUbm = new Usuario();
                adminUbm.setIdUsuario(1);
                adminUbm.setRol(1);
                adminUbm.setNombres("Admin");
                adminUbm.setApellidos("UBM");

                directorDme = new Usuario();
                directorDme.setIdUsuario(3);
                directorDme.setRol(3);
                directorDme.setNombres("Director");
                directorDme.setApellidos("DME");

                directorTitularUe1 = new Usuario();
                directorTitularUe1.setIdUsuario(7);
                directorTitularUe1.setRol(4);
                directorTitularUe1.setNombres("Ramiro");
                directorTitularUe1.setApellidos("Quispe");
                directorTitularUe1.setUnidadEducativa(ue1);
        }

        @Test
        void testEscaneoLibre_EncuentraActivoRegistraVerificacionYSinModificarActivosFijos() {
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                when(activoFijoRepository.findByCodigoPatrimonial("100000000000017"))
                                .thenReturn(Optional.of(activoAula101A));
                when(verificacionRepository.findFirstByActivo_IdActivoOrderByFechaVerificacionDesc(101))
                                .thenReturn(Optional.empty());
                when(verificacionRepository.save(any(VerificacionPerimetral.class))).thenAnswer(inv -> {
                        VerificacionPerimetral v = inv.getArgument(0);
                        v.setIdVerificacion(501);
                        return v;
                });

                EscaneoLibreRequestDTO req = EscaneoLibreRequestDTO.builder()
                                .codigoPatrimonial("100000000000017")
                                .latitud(-16.4957) // Dentro del polígono WKT_PREDIO_1
                                .longitud(-68.1190)
                                .precisionGpsM(6.5)
                                .registrarVerificacion(true)
                                .build();

                EscaneoLibreResponseDTO res = service.escaneoLibre(req, 1);

                assertNotNull(res);
                assertEquals(101, res.getIdActivo());
                assertTrue(res.getVerificacionRegistrada());
                assertEquals(501, res.getIdVerificacionRegistrada());
                assertTrue(res.getResultadoGps().getDentroPerimetro());
                assertEquals(0.0, res.getResultadoGps().getDistanciaMetros());

                verify(verificacionRepository, times(1)).save(any(VerificacionPerimetral.class));
                // REGLA CRÍTICA: Jamás se debe invocar activoFijoRepository.save(...)
                verify(activoFijoRepository, never()).save(any());
                verify(activoFijoRepository, never()).saveAll(any());
        }

        @Test
        void testEscaneoPorAmbiente_ClasificaEnAulaOtroAmbienteFaltantesYNoModificaActivos() {
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(directorTitularUe1));
                when(ambienteRepository.findById(10)).thenReturn(Optional.of(aula101));
                when(activoFijoRepository.findByAmbiente_IdAmbienteAndMarcaBajaFalse(10))
                                .thenReturn(List.of(activoAula101A, activoAula101B));
                when(activoFijoRepository.findByCodigoPatrimonial("100000000000033"))
                                .thenReturn(Optional.of(activoAula102));
                when(verificacionRepository.save(any(VerificacionPerimetral.class)))
                                .thenAnswer(inv -> inv.getArgument(0));

                // 1. Con código de otra aula (100000000000033) debe rechazar atómicamente con IllegalArgumentException
                RegistrarInspeccionAmbienteRequestDTO reqAjeno = RegistrarInspeccionAmbienteRequestDTO.builder()
                                .latitud(-16.4957)
                                .longitud(-68.1190)
                                .precisionGpsM(5.0)
                                .observacion("Revisión trimestral Aula 101")
                                .codigosEscaneados(List.of("100000000000017", "100000000000033"))
                                .build();

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> service.registrarInspeccionAmbiente(10, reqAjeno, 7));
                assertTrue(ex.getMessage().contains("100000000000033"));
                assertTrue(ex.getMessage().contains("Aula 102"));
                verify(verificacionRepository, never()).save(any());

                // 2. Con código válido perteneciente exactamente a Aula 101 -> persiste sin modificar activos_fijos
                RegistrarInspeccionAmbienteRequestDTO reqValido = RegistrarInspeccionAmbienteRequestDTO.builder()
                                .latitud(-16.4957)
                                .longitud(-68.1190)
                                .precisionGpsM(5.0)
                                .observacion("Revisión trimestral Aula 101")
                                .codigosEscaneados(List.of("100000000000017"))
                                .build();

                ResultadoInspeccionAmbienteDTO res = service.registrarInspeccionAmbiente(10, reqValido, 7);

                assertEquals(2, res.getTotalEsperados());
                assertEquals(1, res.getTotalVerificadosEnAula());
                assertEquals(0, res.getTotalDeOtroAmbiente());
                assertEquals(1, res.getTotalFaltantes());
                assertEquals(50.0, res.getPorcentajeVerificado());
                assertTrue(res.getDentroPerimetro());
                assertEquals(20, activoAula102.getAmbiente().getIdAmbiente());
                verify(activoFijoRepository, never()).save(any());
        }

        @Test
        void testEvaluacionToleranciaGps_Dentro25m_Fuera25m_YSinPoligonoSinNpe() {
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(predio1));

                // 1. Dentro del polígono (0 m <= 25 m)
                ValidarUbicacionResponseDTO dentro = service.validarUbicacion(
                                ValidarUbicacionRequestDTO.builder()
                                                .idSieInfraestructura(1).latitud(-16.4957).longitud(-68.1190)
                                                .precisionGpsM(4.0).build(),
                                1);
                assertTrue(dentro.getPoligonoDisponible());
                assertTrue(dentro.getDentroPerimetro());

                // 2. Fuera del polígono (> 25 m, a ~500 m al sur)
                ValidarUbicacionResponseDTO fuera = service.validarUbicacion(
                                ValidarUbicacionRequestDTO.builder()
                                                .idSieInfraestructura(1).latitud(-16.5015).longitud(-68.1190)
                                                .precisionGpsM(8.0).build(),
                                1);
                assertTrue(fuera.getPoligonoDisponible());
                assertFalse(fuera.getDentroPerimetro());
                assertTrue(fuera.getDistanciaMetros() > 25.0);

                // 3. Predio sin polígono cargado -> false sin NPE
                SieInfraestructura predioSinPoligono = new SieInfraestructura();
                predioSinPoligono.setIdSieInfraestructura(2);
                predioSinPoligono.setNombreEdificio("Predio Sin Polígono");
                predioSinPoligono.setAreaPoligonoGps(null);
                when(sieInfraestructuraRepository.findById(2)).thenReturn(Optional.of(predioSinPoligono));

                ValidarUbicacionResponseDTO sinPol = service.validarUbicacion(
                                ValidarUbicacionRequestDTO.builder()
                                                .idSieInfraestructura(2).latitud(-16.4957).longitud(-68.1190).build(),
                                1);
                assertFalse(sinPol.getPoligonoDisponible());
                assertFalse(sinPol.getDentroPerimetro());
                assertNull(sinPol.getDistanciaMetros());
        }

        @Test
        void testControlAcceso_OtroPredio_DmeSoloLectura_YDirectorSalientePermitido() {
                // 1. Director de otro predio -> SecurityException (403)
                SieInfraestructura otroPredio = new SieInfraestructura();
                otroPredio.setIdSieInfraestructura(99);
                UnidadEducativa otraUe = new UnidadEducativa();
                otraUe.setIdUe(99);
                otraUe.setSieInfraestructura(otroPredio);

                Usuario dirOtroPredio = new Usuario();
                dirOtroPredio.setIdUsuario(44);
                dirOtroPredio.setRol(4);
                dirOtroPredio.setUnidadEducativa(otraUe);

                when(usuarioRepository.findById(44)).thenReturn(Optional.of(dirOtroPredio));
                when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(predio1));
                when(relevoCustodiaRepository.findByUsuarioParticipante(44)).thenReturn(Collections.emptyList());

                assertThrows(SecurityException.class, () -> service.validarUbicacion(
                                ValidarUbicacionRequestDTO.builder().idSieInfraestructura(1).latitud(-16.4957)
                                                .longitud(-68.1190).build(),
                                44));

                // 2. DME (Rol 3): puede consultar resumen pero recibe 403 al intentar escanear
                when(usuarioRepository.findById(3)).thenReturn(Optional.of(directorDme));
                when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue1));
                when(ambienteRepository
                                .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByNombreAmbienteAsc(
                                                1))
                                .thenReturn(List.of(aula101));
                when(activoFijoRepository.findByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalse(1))
                                .thenReturn(List.of(activoAula101A));
                when(verificacionRepository
                                .findTop50BySieInfraestructura_IdSieInfraestructuraOrderByFechaVerificacionDesc(1))
                                .thenReturn(Collections.emptyList());

                ResumenInspeccionUeDTO resumenDme = service.obtenerResumenUe(1, 3);
                assertNotNull(resumenDme);
                assertEquals(1, resumenDme.getTotalActivosVigentes());

                assertThrows(SecurityException.class, () -> service.escaneoLibre(
                                EscaneoLibreRequestDTO.builder().codigoPatrimonial("100000000000017").build(), 3));

                // 3. Director Saliente (Rol 4 con relevo abierto sobre UE 1): SÍ puede
                // verificar
                Usuario dirSaliente = new Usuario();
                dirSaliente.setIdUsuario(4);
                dirSaliente.setRol(4);
                dirSaliente.setUnidadEducativa(otraUe); // Ya titular en otra UE, pero saliente en UE 1

                RelevoCustodia relevoAbierto = new RelevoCustodia();
                relevoAbierto.setDirectorSaliente(dirSaliente);
                relevoAbierto.setUnidadEducativa(ue1);
                relevoAbierto.setEstadoRelevo("PENDIENTE_FIRMA");

                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirSaliente));
                when(relevoCustodiaRepository.findByUsuarioParticipante(4)).thenReturn(List.of(relevoAbierto));
                when(activoFijoRepository.findByCodigoPatrimonial("100000000000017"))
                                .thenReturn(Optional.of(activoAula101A));
                when(verificacionRepository.findFirstByActivo_IdActivoOrderByFechaVerificacionDesc(101))
                                .thenReturn(Optional.empty());
                when(verificacionRepository.save(any(VerificacionPerimetral.class)))
                                .thenAnswer(inv -> inv.getArgument(0));

                EscaneoLibreResponseDTO resSaliente = service.escaneoLibre(
                                EscaneoLibreRequestDTO.builder()
                                                .codigoPatrimonial("100000000000017")
                                                .idSieInfraestructuraInspeccion(1)
                                                .latitud(-16.4957).longitud(-68.1190).registrarVerificacion(true)
                                                .build(),
                                4);
                assertNotNull(resSaliente);
                assertTrue(resSaliente.getVerificacionRegistrada());
        }

        @Test
        void testGenerarConstanciaPdfAmbiente_RetornaPdfValido() {
                VerificacionPerimetral verif = VerificacionPerimetral.builder()
                                .idVerificacion(1)
                                .activo(activoAula101A)
                                .sieInfraestructura(predio1)
                                .ambienteEscaneado(aula101)
                                .ambienteRegistrado(aula101)
                                .usuarioVerificador(directorTitularUe1)
                                .modoEscaneo("AMBIENTE")
                                .latitud(-16.4957)
                                .longitud(-68.1190)
                                .precisionGpsM(5.0)
                                .distanciaPerimetroM(0.0)
                                .dentroPerimetro(true)
                                .coincideAmbiente(true)
                                .fechaVerificacion(LocalDateTime.now())
                                .build();

                when(usuarioRepository.findById(7)).thenReturn(Optional.of(directorTitularUe1));
                when(ambienteRepository.findById(10)).thenReturn(Optional.of(aula101));
                when(activoFijoRepository.findByAmbiente_IdAmbienteAndMarcaBajaFalse(10))
                                .thenReturn(List.of(activoAula101A, activoAula101B));
                when(verificacionRepository.findTop50ByAmbienteEscaneado_IdAmbienteOrderByFechaVerificacionDesc(10))
                                .thenReturn(List.of(verif));
                when(verificacionRepository.findByActivo_IdActivoInOrderByFechaVerificacionDesc(List.of(101, 102)))
                                .thenReturn(List.of(verif));

                byte[] pdfBytes = service.generarConstanciaPdfAmbiente(10, 7);

                assertNotNull(pdfBytes);
                assertTrue(pdfBytes.length > 500, "El PDF debe contener contenido válido");
                String header = new String(pdfBytes, 0, 5, StandardCharsets.ISO_8859_1);
                assertEquals("%PDF-", header, "El archivo debe iniciar con cabecera estándar %PDF-");
        }

        @Test
        void testSinPostGis_EscaneoLibreYAmbienteEvaluanGeometriaJavaYNoInvocanPostGisNiModificanActivos() {
                service.setPostGisDisponibleForTest(false);

                when(usuarioRepository.findById(7)).thenReturn(Optional.of(directorTitularUe1));
                when(activoFijoRepository.findByCodigoPatrimonial("100000000000017"))
                                .thenReturn(Optional.of(activoAula101A));
                when(verificacionRepository.findFirstByActivo_IdActivoOrderByFechaVerificacionDesc(101))
                                .thenReturn(Optional.empty());
                when(verificacionRepository.save(any(VerificacionPerimetral.class))).thenAnswer(inv -> {
                        VerificacionPerimetral v = inv.getArgument(0);
                        v.setIdVerificacion(901);
                        return v;
                });

                // 1. Escaneo Libre con punto DENTRO del polígono (distancia 0 m <= 25 m)
                EscaneoLibreResponseDTO resLibre = service.escaneoLibre(
                                EscaneoLibreRequestDTO.builder()
                                                .codigoPatrimonial("100000000000017")
                                                .latitud(-16.4957)
                                                .longitud(-68.1190)
                                                .precisionGpsM(6.0)
                                                .registrarVerificacion(true)
                                                .build(),
                                7);

                assertTrue(resLibre.getVerificacionRegistrada());
                assertEquals(901, resLibre.getIdVerificacionRegistrada());
                assertTrue(resLibre.getResultadoGps().getDentroPerimetro());
                assertEquals(0.0, resLibre.getResultadoGps().getDistanciaMetros());

                // 2. Escaneo por Ambiente con punto a ~10 m del borde norte (-16.49491,
                // -68.1190) -> dentro (<= 25 m)
                when(ambienteRepository.findById(10)).thenReturn(Optional.of(aula101));
                when(activoFijoRepository.findByAmbiente_IdAmbienteAndMarcaBajaFalse(10))
                                .thenReturn(List.of(activoAula101A, activoAula101B));

                ResultadoInspeccionAmbienteDTO resAmb = service.registrarInspeccionAmbiente(
                                10,
                                RegistrarInspeccionAmbienteRequestDTO.builder()
                                                .latitud(-16.49491)
                                                .longitud(-68.1190)
                                                .precisionGpsM(8.0)
                                                .codigosEscaneados(List.of("100000000000017"))
                                                .build(),
                                7);

                assertTrue(resAmb.getDentroPerimetro());
                assertTrue(resAmb.getDistanciaMetros() > 0.0 && resAmb.getDistanciaMetros() <= 25.0);
                assertEquals(1, resAmb.getTotalVerificadosEnAula());

                // Regla crítica: jamás invocar consulta nativa PostGIS cuando no está
                // disponible, ni modificar activos_fijos
                verify(verificacionRepository, never()).evaluarPerimetroPostGis(any(), any(), any());
                verify(verificacionRepository, times(2)).save(any(VerificacionPerimetral.class));
                verify(activoFijoRepository, never()).save(any());
                verify(activoFijoRepository, never()).saveAll(any());
        }

        @Test
        void testAlertaUbicacion_ActivoDeUeAEscaneadoEnEdificioUeB_NotificaDirectorCustodioSinModificarActivo() {
                service.setPostGisDisponibleForTest(false);
                ue1.setUsuarioDirectorTitularActual(directorTitularUe1.getIdUsuario());

                SieInfraestructura predio2 = new SieInfraestructura();
                predio2.setIdSieInfraestructura(2);
                predio2.setNombreEdificio("Edificio Escolar Bolívar");
                predio2.setAreaPoligonoGps(
                                "POLYGON((-68.1300 -16.5050, -68.1280 -16.5050, -68.1280 -16.5065, -68.1300 -16.5065, -68.1300 -16.5050))");

                UnidadEducativa ue2 = new UnidadEducativa();
                ue2.setIdUe(20);
                ue2.setNombreColegio("U.E. Bolívar Tarde");
                ue2.setSieInfraestructura(predio2);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                when(usuarioRepository.findById(directorTitularUe1.getIdUsuario()))
                                .thenReturn(Optional.of(directorTitularUe1));
                when(sieInfraestructuraRepository.findById(2)).thenReturn(Optional.of(predio2));
                when(activoFijoRepository.findByCodigoPatrimonial("100000000000017"))
                                .thenReturn(Optional.of(activoAula101A));
                when(verificacionRepository.findFirstByActivo_IdActivoOrderByFechaVerificacionDesc(101))
                                .thenReturn(Optional.empty());
                when(verificacionRepository.save(any(VerificacionPerimetral.class)))
                                .thenAnswer(inv -> inv.getArgument(0));
                when(notificacionRepository
                                .existsByUsuarioDestinoAndTituloAlertaAndMensajeAlertaContainingAndFechaEmisionAfter(
                                                any(), any(), any(), any()))
                                .thenReturn(false);

                EscaneoLibreResponseDTO res = service.escaneoLibre(
                                EscaneoLibreRequestDTO.builder()
                                                .codigoPatrimonial("100000000000017")
                                                .idSieInfraestructuraInspeccion(2)
                                                .latitud(-16.5057)
                                                .longitud(-68.1290)
                                                .precisionGpsM(6.0)
                                                .registrarVerificacion(true)
                                                .build(),
                                1);

                assertTrue(Boolean.TRUE.equals(res.getAlertaUbicacionEnviada()));
                assertTrue(Boolean.TRUE.equals(res.getAlertaUbmEnviada()));
                assertNotNull(res.getDestinatarioAlerta());
                assertTrue(res.getLugarHallazgoResumen().contains("Edificio Escolar Bolívar"));

                ArgumentCaptor<VerificacionPerimetral> verifCaptor = ArgumentCaptor
                                .forClass(VerificacionPerimetral.class);
                verify(verificacionRepository, times(1)).save(verifCaptor.capture());
                VerificacionPerimetral verifGuardada = verifCaptor.getValue();
                assertEquals(Boolean.FALSE, verifGuardada.getPerteneceUe());
                assertEquals(InspeccionPerimetralServiceImpl.TIPO_DISC_OTRA_UE_EDIFICIO,
                                verifGuardada.getTipoDiscrepancia());
                assertNotNull(verifGuardada.getLugarHallazgo());
                assertTrue(verifGuardada.getLugarHallazgo().contains("Edificio Escolar Bolívar"));

                ArgumentCaptor<NotificacionCreateDTO> captor = ArgumentCaptor.forClass(NotificacionCreateDTO.class);
                verify(notificacionService, times(2)).crearNotificacion(captor.capture());
                NotificacionCreateDTO notifDir = captor.getAllValues().get(0);
                NotificacionCreateDTO notifUbm = captor.getAllValues().get(1);
                assertEquals(directorTitularUe1.getIdUsuario(), notifDir.getUsuarioDestino());
                assertEquals(InspeccionPerimetralServiceImpl.TITULO_ALERTA_UBICACION, notifDir.getTituloAlerta());
                assertTrue(notifDir.getMensajeAlerta().contains("100000000000017"));
                assertTrue(notifDir.getMensajeAlerta().contains("Edificio Escolar Bolívar"));
                assertNull(notifUbm.getUsuarioDestino());
                assertEquals(1, notifUbm.getRolDestino());
                assertEquals(InspeccionPerimetralServiceImpl.TITULO_ALERTA_UBM_UBICACION, notifUbm.getTituloAlerta());
                assertTrue(notifUbm.getMensajeAlerta().contains("Edificio Escolar Bolívar"));

                // Regla crítica: CERO escrituras en activos_fijos
                verify(activoFijoRepository, never()).save(any());
                verify(activoFijoRepository, never()).saveAll(any());
        }

        @Test
        void testAlertaUbicacion_FueraDePerimetroGpsEnOtroEdificioSie_IdentificaOtroEdificioYCoordenadas() {
                service.setPostGisDisponibleForTest(false);
                ue1.setUsuarioDirectorTitularActual(directorTitularUe1.getIdUsuario());

                SieInfraestructura predio2 = new SieInfraestructura();
                predio2.setIdSieInfraestructura(2);
                predio2.setNombreEdificio("Edificio Escolar Ayacucho");
                predio2.setMarcaBaja(false);
                predio2.setAreaPoligonoGps(
                                "POLYGON((-68.1300 -16.5050, -68.1280 -16.5050, -68.1280 -16.5065, -68.1300 -16.5065, -68.1300 -16.5050))");

                UnidadEducativa ue2 = new UnidadEducativa();
                ue2.setIdUe(21);
                ue2.setNombreColegio("U.E. Ayacucho Mañana");
                ue2.setSieInfraestructura(predio2);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                when(usuarioRepository.findById(directorTitularUe1.getIdUsuario()))
                                .thenReturn(Optional.of(directorTitularUe1));
                when(activoFijoRepository.findByCodigoPatrimonial("100000000000017"))
                                .thenReturn(Optional.of(activoAula101A));
                when(verificacionRepository.findFirstByActivo_IdActivoOrderByFechaVerificacionDesc(101))
                                .thenReturn(Optional.empty());
                when(verificacionRepository.save(any(VerificacionPerimetral.class))).thenAnswer(inv -> {
                        VerificacionPerimetral v = inv.getArgument(0);
                        v.setIdVerificacion(955);
                        return v;
                });
                when(sieInfraestructuraRepository.findAll()).thenReturn(List.of(predio1, predio2));
                when(unidadEducativaRepository
                                .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(2))
                                .thenReturn(List.of(ue2));
                when(notificacionRepository
                                .existsByUsuarioDestinoAndTituloAlertaAndMensajeAlertaContainingAndFechaEmisionAfter(
                                                any(), any(), any(), any()))
                                .thenReturn(false);

                // Coordenadas caen dentro de predio2 (muy lejos de predio1)
                EscaneoLibreResponseDTO res = service.escaneoLibre(
                                EscaneoLibreRequestDTO.builder()
                                                .codigoPatrimonial("100000000000017")
                                                .latitud(-16.5057)
                                                .longitud(-68.1290)
                                                .precisionGpsM(5.0)
                                                .registrarVerificacion(true)
                                                .build(),
                                1);

                assertTrue(Boolean.TRUE.equals(res.getAlertaUbicacionEnviada()));
                assertTrue(res.getLugarHallazgoResumen().contains("Edificio Escolar Ayacucho"));
                assertTrue(res.getLugarHallazgoResumen().contains("U.E. Ayacucho Mañana"));
                assertTrue(res.getLugarHallazgoResumen().contains("-16.505700"));

                ArgumentCaptor<NotificacionCreateDTO> captor = ArgumentCaptor.forClass(NotificacionCreateDTO.class);
                verify(notificacionService, times(2)).crearNotificacion(captor.capture());
                assertTrue(captor.getAllValues().get(0).getMensajeAlerta().contains("Edificio Escolar Ayacucho"));
                assertTrue(captor.getAllValues().get(0).getMensajeAlerta().contains("-16.505700"));
                assertEquals(1, captor.getAllValues().get(1).getRolDestino());
                verify(activoFijoRepository, never()).save(any());
        }

        @Test
        void testAlertaUbicacion_AmbienteCompartidoDeSuPropioPredioDentroPerimetro_NoEnviaNotificacion() {
                service.setPostGisDisponibleForTest(false);
                ue1.setUsuarioDirectorTitularActual(directorTitularUe1.getIdUsuario());

                Ambiente labCompartido = new Ambiente();
                labCompartido.setIdAmbiente(15);
                labCompartido.setNombreAmbiente("Laboratorio Compartido");
                labCompartido.setTipoUso(2);
                labCompartido.setSieInfraestructura(predio1);
                labCompartido.setUnidadEducativa(null); // Ambiente compartido

                ActivoFijo activoLab = new ActivoFijo();
                activoLab.setIdActivo(115);
                activoLab.setCodigoPatrimonial("100000000000017");
                activoLab.setAmbiente(labCompartido);
                activoLab.setCatalogoBien(activoAula101A.getCatalogoBien());
                activoLab.setEstadoFisico(1);
                activoLab.setEsOperativo(true);
                activoLab.setEstadoLegal(1);
                activoLab.setMarcaBaja(false);

                when(usuarioRepository.findById(7)).thenReturn(Optional.of(directorTitularUe1));
                when(ambienteRepository.findById(15)).thenReturn(Optional.of(labCompartido));
                when(activoFijoRepository.findByAmbiente_IdAmbienteAndMarcaBajaFalse(15))
                                .thenReturn(List.of(activoLab));
                when(verificacionRepository.save(any(VerificacionPerimetral.class)))
                                .thenAnswer(inv -> inv.getArgument(0));

                ResultadoInspeccionAmbienteDTO res = service.registrarInspeccionAmbiente(
                                15,
                                RegistrarInspeccionAmbienteRequestDTO.builder()
                                                .latitud(-16.4957)
                                                .longitud(-68.1190)
                                                .precisionGpsM(5.0)
                                                .codigosEscaneados(List.of("100000000000017"))
                                                .build(),
                                7);

                assertFalse(Boolean.TRUE.equals(res.getAlertaUbicacionEnviada()));
                assertNull(res.getDestinatarioAlerta());
                verify(notificacionService, never()).crearNotificacion(any());
                verify(verificacionRepository, times(1)).save(any(VerificacionPerimetral.class));
        }

        @Test
        void testAlertaUbicacion_FalloEnNotificacionSecundaria_NoInterrumpePersistenciaDeVerificacion() {
                service.setPostGisDisponibleForTest(false);
                ue1.setUsuarioDirectorTitularActual(directorTitularUe1.getIdUsuario());

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                when(usuarioRepository.findById(directorTitularUe1.getIdUsuario()))
                                .thenReturn(Optional.of(directorTitularUe1));
                when(activoFijoRepository.findByCodigoPatrimonial("100000000000017"))
                                .thenReturn(Optional.of(activoAula101A));
                when(verificacionRepository.findFirstByActivo_IdActivoOrderByFechaVerificacionDesc(101))
                                .thenReturn(Optional.empty());
                when(verificacionRepository.save(any(VerificacionPerimetral.class))).thenAnswer(inv -> {
                        VerificacionPerimetral v = inv.getArgument(0);
                        v.setIdVerificacion(960);
                        return v;
                });
                when(sieInfraestructuraRepository.findAll()).thenReturn(List.of(predio1));
                when(notificacionRepository
                                .existsByUsuarioDestinoAndTituloAlertaAndMensajeAlertaContainingAndFechaEmisionAfter(
                                                any(), any(), any(), any()))
                                .thenReturn(false);
                doThrow(new RuntimeException("Fallo simulado en notificación"))
                                .when(notificacionService).crearNotificacion(any(NotificacionCreateDTO.class));

                EscaneoLibreResponseDTO res = service.escaneoLibre(
                                EscaneoLibreRequestDTO.builder()
                                                .codigoPatrimonial("100000000000017")
                                                .latitud(-16.5200)
                                                .longitud(-68.1500)
                                                .precisionGpsM(10.0)
                                                .registrarVerificacion(true)
                                                .build(),
                                1);

                assertTrue(res.getVerificacionRegistrada());
                assertEquals(960, res.getIdVerificacionRegistrada());
                assertFalse(Boolean.TRUE.equals(res.getAlertaUbicacionEnviada()));
                verify(verificacionRepository, times(1)).save(any(VerificacionPerimetral.class));
                verify(activoFijoRepository, never()).save(any());
        }

        @Test
        void testListarDiscrepanciasUbicacion_Rol1UbmVeGlobalYRol4SoloSuUe() {
                ue1.setUsuarioDirectorTitularActual(directorTitularUe1.getIdUsuario());

                SieInfraestructura predio2 = new SieInfraestructura();
                predio2.setIdSieInfraestructura(2);
                predio2.setNombreEdificio("Edificio Escolar Bolívar");

                SieInfraestructura predio3 = new SieInfraestructura();
                predio3.setIdSieInfraestructura(3);
                predio3.setNombreEdificio("Edificio Escolar Ayacucho");

                Usuario directorUe2 = new Usuario();
                directorUe2.setIdUsuario(14);
                directorUe2.setNombres("Carlos");
                directorUe2.setApellidos("Quispe");
                directorUe2.setRol(4);
                directorUe2.setMarcaBaja(false);

                UnidadEducativa ue2 = new UnidadEducativa();
                ue2.setIdUe(20);
                ue2.setNombreColegio("U.E. Bolívar Tarde");
                ue2.setSieInfraestructura(predio2);
                ue2.setUsuarioDirectorTitularActual(14);
                directorUe2.setUnidadEducativa(ue2);

                Ambiente aulaBolivar = new Ambiente();
                aulaBolivar.setIdAmbiente(201);
                aulaBolivar.setNombreAmbiente("Aula 3ro B");
                aulaBolivar.setSieInfraestructura(predio2);
                aulaBolivar.setUnidadEducativa(ue2);

                Ambiente aulaAyacucho = new Ambiente();
                aulaAyacucho.setIdAmbiente(301);
                aulaAyacucho.setNombreAmbiente("Laboratorio Física");
                aulaAyacucho.setSieInfraestructura(predio3);

                CatalogoBien cat2 = new CatalogoBien();
                cat2.setNombreBien("Proyector Multimedia");
                ActivoFijo activoUe2 = new ActivoFijo();
                activoUe2.setIdActivo(202);
                activoUe2.setCodigoPatrimonial("100000000000202");
                activoUe2.setCatalogoBien(cat2);
                activoUe2.setAmbiente(aulaBolivar);
                activoUe2.setUsuarioCustodio(14);

                VerificacionPerimetral disc1 = VerificacionPerimetral.builder()
                                .idVerificacion(801)
                                .activo(activoAula101A)
                                .sieInfraestructura(predio2)
                                .ambienteEscaneado(aulaBolivar)
                                .ambienteRegistrado(aula101)
                                .usuarioVerificador(adminUbm)
                                .modoEscaneo("AMBIENTE")
                                .latitud(-16.5057)
                                .longitud(-68.1290)
                                .distanciaPerimetroM(410.0)
                                .dentroPerimetro(false)
                                .coincideAmbiente(false)
                                .perteneceUe(false)
                                .tipoDiscrepancia(InspeccionPerimetralServiceImpl.TIPO_DISC_OTRA_UE_EDIFICIO)
                                .lugarHallazgo("Hallado en Edificio SIE \"Edificio Escolar Bolívar\", ambiente \"Aula 3ro B\"")
                                .fechaVerificacion(LocalDateTime.now())
                                .build();

                VerificacionPerimetral disc2 = VerificacionPerimetral.builder()
                                .idVerificacion(802)
                                .activo(activoUe2)
                                .sieInfraestructura(predio3)
                                .ambienteEscaneado(aulaAyacucho)
                                .ambienteRegistrado(aulaBolivar)
                                .usuarioVerificador(adminUbm)
                                .modoEscaneo("LIBRE")
                                .latitud(-16.5120)
                                .longitud(-68.1350)
                                .distanciaPerimetroM(820.5)
                                .dentroPerimetro(false)
                                .coincideAmbiente(false)
                                .perteneceUe(false)
                                .tipoDiscrepancia(InspeccionPerimetralServiceImpl.TIPO_DISC_FUERA_PERIMETRO)
                                .lugarHallazgo("Hallado en Edificio SIE \"Edificio Escolar Ayacucho\" (GPS -16.512000, -68.135000)")
                                .fechaVerificacion(LocalDateTime.now().minusMinutes(5))
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                when(usuarioRepository.findById(directorTitularUe1.getIdUsuario()))
                                .thenReturn(Optional.of(directorTitularUe1));
                when(usuarioRepository.findById(14)).thenReturn(Optional.of(directorUe2));
                when(verificacionRepository.findByPerteneceUeFalseOrderByFechaVerificacionDesc())
                                .thenReturn(List.of(disc1, disc2));

                // 1. Rol 1 (ADMIN_UBM) recibe vista global de TODAS las U.E.
                DiscrepanciasUbicacionResponseDTO resUbm = service.listarDiscrepanciasUbicacion(null, null, null, null,
                                1);
                assertTrue(resUbm.isEsVistaGlobal());
                assertEquals(2L, resUbm.getTotalDiscrepancias());
                assertEquals(1L, resUbm.getPorOtraUe());
                assertEquals(1L, resUbm.getPorFueraPerimetro());
                assertEquals(2, resUbm.getDiscrepancias().size());
                assertEquals(ue1.getNombreColegio(), resUbm.getDiscrepancias().get(0).getNombreUePropietaria());
                assertEquals("U.E. Bolívar Tarde", resUbm.getDiscrepancias().get(1).getNombreUePropietaria());
                assertTrue(resUbm.getDiscrepancias().get(0).getLugarHallazgo().contains("Edificio Escolar Bolívar"));
                assertTrue(resUbm.getDiscrepancias().get(1).getNombreDirectorCustodio().contains("Carlos"));

                // 2. Rol 4 (Director UE 1) recibe únicamente las discrepancias vinculadas a su
                // propia U.E.
                DiscrepanciasUbicacionResponseDTO resDir = service.listarDiscrepanciasUbicacion(
                                null, null, null, null, directorTitularUe1.getIdUsuario());
                assertFalse(resDir.isEsVistaGlobal());
                assertEquals(1L, resDir.getTotalDiscrepancias());
                assertEquals(1, resDir.getDiscrepancias().size());
                assertEquals("100000000000017", resDir.getDiscrepancias().get(0).getCodigoPatrimonial());
                assertEquals(ue1.getNombreColegio(), resDir.getDiscrepancias().get(0).getNombreUePropietaria());
        }
}
