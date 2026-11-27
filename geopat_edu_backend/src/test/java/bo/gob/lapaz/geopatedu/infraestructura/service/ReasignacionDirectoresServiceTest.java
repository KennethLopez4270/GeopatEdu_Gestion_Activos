package bo.gob.lapaz.geopatedu.infraestructura.service;

import bo.gob.lapaz.geopatedu.infraestructura.dto.EjecutarReasignacionRequestDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.EjecutarReasignacionResponseDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ReasignacionFilaDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionReasignacionResponseDTO;
import bo.gob.lapaz.geopatedu.infraestructura.entity.HistorialAsignacionDirector;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.HistorialAsignacionDirectorRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReasignacionDirectoresServiceTest {

        @Mock
        private UnidadEducativaRepository unidadEducativaRepository;

        @Mock
        private UsuarioRepository usuarioRepository;

        @Mock
        private HistorialAsignacionDirectorRepository historialAsignacionDirectorRepository;

        @Mock
        private RelevoCustodiaRepository relevoCustodiaRepository;

        @Mock
        private ActivoFijoRepository activoFijoRepository;

        @Mock
        private BitacoraAuditoriaService bitacoraAuditoriaService;

        @Mock
        private NotificacionService notificacionService;

        @InjectMocks
        private ReasignacionDirectoresServiceImpl reasignacionService;

        private Usuario ubm;
        private Usuario dirA;
        private Usuario dirB;
        private UnidadEducativa ue1;
        private UnidadEducativa ue2;

        @BeforeEach
        void setUp() {
                ubm = new Usuario();
                ubm.setIdUsuario(1);
                ubm.setRol(1); // Rol 1 UBM autorizado para reasignación
                ubm.setNombres("Admin");
                ubm.setApellidos("UBM");

                dirA = new Usuario();
                dirA.setIdUsuario(4);
                dirA.setRol(4);
                dirA.setCarnetIdentidad("4000004");
                dirA.setNombres("Víctor Hugo");
                dirA.setApellidos("Morales");

                dirB = new Usuario();
                dirB.setIdUsuario(7);
                dirB.setRol(4);
                dirB.setCarnetIdentidad("7000007");
                dirB.setNombres("Carlos");
                dirB.setApellidos("Condori");

                SieInfraestructura infra1 = new SieInfraestructura();
                infra1.setIdSieInfraestructura(1);
                infra1.setNombreEdificio("Edificio Copacabana");

                ue1 = new UnidadEducativa();
                ue1.setIdUe(1);
                ue1.setCodigoSieAcademico("80730091");
                ue1.setNombreColegio("U.E. Copacabana");
                ue1.setSieInfraestructura(infra1);
                ue1.setUsuarioDirectorTitularActual(4); // dirA es titular
                dirA.setUnidadEducativa(ue1);

                SieInfraestructura infra2 = new SieInfraestructura();
                infra2.setIdSieInfraestructura(2);
                infra2.setNombreEdificio("Edificio Bolívar");

                ue2 = new UnidadEducativa();
                ue2.setIdUe(2);
                ue2.setCodigoSieAcademico("80730092");
                ue2.setNombreColegio("U.E. Simón Bolívar");
                ue2.setSieInfraestructura(infra2);
                ue2.setUsuarioDirectorTitularActual(7); // dirB es titular
                dirB.setUnidadEducativa(ue2);
        }

        @Test
        void testValidarMasivo_Exitoso() {
                ue2.setUsuarioDirectorTitularActual(null);
                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
                when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(10L);

                ReasignacionFilaDTO fila = ReasignacionFilaDTO.builder()
                                .codigoSie("80730091")
                                .ciDirectorNuevo("7000007")
                                .build();

                ValidacionReasignacionResponseDTO resp = reasignacionService.validarMasivo(List.of(fila));

                assertTrue(resp.isEsValidoParaEjecutar());
                assertEquals(1, resp.getTotalValidos());
                assertEquals(0, resp.getTotalErrores());
                ReasignacionFilaDTO resFila = resp.getFilas().get(0);
                assertEquals("VALIDO", resFila.getEstadoValidacion());
                assertTrue(resFila.isRequiereRelevo());
                assertEquals(10L, resFila.getTotalActivosCustodioSaliente());
        }

        @Test
        void testValidarMasivo_DirectorNoRegistrado_RetornaError() {
                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("9999999")).thenReturn(Optional.empty());

                ReasignacionFilaDTO fila = ReasignacionFilaDTO.builder()
                                .codigoSie("80730091")
                                .ciDirectorNuevo("9999999")
                                .build();

                ValidacionReasignacionResponseDTO resp = reasignacionService.validarMasivo(List.of(fila));

                assertFalse(resp.isEsValidoParaEjecutar());
                assertEquals(1, resp.getTotalErrores());
                assertTrue(resp.getFilas().get(0).getMensaje()
                                .contains("Director no registrado; debe registrarse primero"));
        }

        @Test
        void testValidarMasivo_CambiosCruzados_EnMismoLote_Permitido() {
                // En este lote: UE1 -> DirB, y UE2 -> DirA (rotación directa cruzada)
                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirB));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("4000004")).thenReturn(Optional.of(dirA));
                when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(5L);
                when(activoFijoRepository.contarActivosCustodioEnUe(7, 2)).thenReturn(8L);

                List<ReasignacionFilaDTO> filas = List.of(
                                ReasignacionFilaDTO.builder().codigoSie("80730091").ciDirectorNuevo("7000007").build(),
                                ReasignacionFilaDTO.builder().codigoSie("80730092").ciDirectorNuevo("4000004").build());

                ValidacionReasignacionResponseDTO resp = reasignacionService.validarMasivo(filas);

                assertTrue(resp.isEsValidoParaEjecutar());
                assertEquals(2, resp.getTotalValidos());
                assertEquals(0, resp.getTotalErrores());
                assertTrue(resp.getFilas().get(0).isEsCambioCruzado());
                assertTrue(resp.getFilas().get(1).isEsCambioCruzado());
        }

        @Test
        void testValidarMasivo_DirectorTitularFueraDelLote_Rechazado() {
                // DirB es titular en UE2, pero el lote solo contiene a UE1 -> DirB (dejando UE2
                // sin liberar)
                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
                when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(5L);

                List<ReasignacionFilaDTO> filas = List.of(
                                ReasignacionFilaDTO.builder().codigoSie("80730091").ciDirectorNuevo("7000007").build());

                ValidacionReasignacionResponseDTO resp = reasignacionService.validarMasivo(filas);

                assertFalse(resp.isEsValidoParaEjecutar());
                assertEquals(1, resp.getTotalErrores());
                assertTrue(resp.getFilas().get(0).getMensaje()
                                .contains("ya es titular de U.E. Simón Bolívar (SIE: 80730092)"));
        }

        @Test
        void testEjecutarReasignacion_UeSinActivos_SinRelevoAutomatico() {
                ue2.setUsuarioDirectorTitularActual(null);
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
                // Saliente NO tiene activos
                when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(0L);

                when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue1));
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirB));

                EjecutarReasignacionRequestDTO dto = EjecutarReasignacionRequestDTO.builder()
                                .filas(List.of(ReasignacionFilaDTO.builder().codigoSie("80730091")
                                                .ciDirectorNuevo("7000007").build()))
                                .gestion(2026)
                                .tipoAsignacion("INTERFAZ_INDIVIDUAL")
                                .observaciones("Asignación de prueba sin activos")
                                .build();

                EjecutarReasignacionResponseDTO res = reasignacionService.ejecutarReasignacion(dto, 1);

                assertEquals(1, res.getTotalReasignados());
                assertEquals(0, res.getTotalRelevosCreados());
                assertEquals(1, res.getTotalSinRelevo());

                verify(relevoCustodiaRepository, never()).save(any(RelevoCustodia.class));
                verify(historialAsignacionDirectorRepository).save(any(HistorialAsignacionDirector.class));
                assertEquals(7, ue1.getUsuarioDirectorTitularActual());
        }

        @Test
        void testEjecutarReasignacion_ConActivos_CreaRelevoAutomatico() {
                ue2.setUsuarioDirectorTitularActual(null);
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
                // Saliente TIENE 12 activos
                when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(12L);

                when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue1));
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirB));

                RelevoCustodia relCreado = RelevoCustodia.builder()
                                .idRelevo(101)
                                .estadoRelevo("PENDIENTE_FIRMA")
                                .build();
                when(relevoCustodiaRepository.save(any(RelevoCustodia.class))).thenReturn(relCreado);

                EjecutarReasignacionRequestDTO dto = EjecutarReasignacionRequestDTO.builder()
                                .filas(List.of(ReasignacionFilaDTO.builder().codigoSie("80730091")
                                                .ciDirectorNuevo("7000007").build()))
                                .gestion(2026)
                                .tipoAsignacion("MASIVA_ARCHIVO")
                                .build();

                EjecutarReasignacionResponseDTO res = reasignacionService.ejecutarReasignacion(dto, 1);

                assertEquals(1, res.getTotalReasignados());
                assertEquals(1, res.getTotalRelevosCreados());
                assertEquals(0, res.getTotalSinRelevo());

                verify(relevoCustodiaRepository).save(any(RelevoCustodia.class));
                verify(historialAsignacionDirectorRepository).save(any(HistorialAsignacionDirector.class));
                verify(bitacoraAuditoriaService).registrarEvento(any());
                assertEquals(7, ue1.getUsuarioDirectorTitularActual());
                assertEquals(1, dirB.getUnidadEducativa().getIdUe());
        }

        @Test
        void testEjecutarReasignacion_FalloEnUnaFila_LanzaExcepcion() {
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                // Director no existe
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("9999999")).thenReturn(Optional.empty());

                EjecutarReasignacionRequestDTO dto = EjecutarReasignacionRequestDTO.builder()
                                .filas(List.of(ReasignacionFilaDTO.builder().codigoSie("80730091")
                                                .ciDirectorNuevo("9999999").build()))
                                .build();

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> reasignacionService.ejecutarReasignacion(dto, 1));

                assertTrue(ex.getMessage().contains("Director no registrado"));
                verify(unidadEducativaRepository, never()).save(any());
                verify(historialAsignacionDirectorRepository, never()).save(any());
        }

        @Test
        void testParsearArchivoCsv_Exitoso() {
                ue2.setUsuarioDirectorTitularActual(null);
                String csvContent = "codigo_sie,ci_director_nuevo\n80730091,7000007\n";
                MockMultipartFile file = new MockMultipartFile(
                                "archivo", "reasignacion.csv", "text/csv", csvContent.getBytes(StandardCharsets.UTF_8));

                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
                when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(0L);

                ValidacionReasignacionResponseDTO res = reasignacionService.parsearYValidarArchivo(file);

                assertNotNull(res);
                assertEquals(1, res.getTotalFilas());
                assertEquals(1, res.getTotalValidos());
                assertEquals(1, res.getTotalUesNoMencionadas());
        }

        @Test
        void testValidarMasivo_RatificacionMismoDirector_MarcaSinCambioYNoEjecutableSinCambiosEfectivos() {
                // En este caso, el director nuevo es el mismo que el actual (dirA con CI
                // 4000004 en UE1)
                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("4000004")).thenReturn(Optional.of(dirA));

                ReasignacionFilaDTO fila = ReasignacionFilaDTO.builder()
                                .codigoSie("80730091")
                                .ciDirectorNuevo("4000004")
                                .build();

                ValidacionReasignacionResponseDTO resp = reasignacionService.validarMasivo(List.of(fila));

                assertFalse(resp.isEsValidoParaEjecutar());
                assertEquals(0, resp.getTotalValidos());
                assertEquals(1, resp.getTotalSinCambio());
                assertEquals(0, resp.getTotalErrores());

                ReasignacionFilaDTO f = resp.getFilas().get(0);
                assertEquals("SIN_CAMBIO", f.getEstadoValidacion());
                assertFalse(f.isRequiereRelevo());
                assertEquals(0L, f.getTotalActivosCustodioSaliente());
                assertTrue(f.getMensaje().contains("Ya es el titular actual (sin cambio)"));
        }

        @Test
        void testEjecutarReasignacion_SoloSinCambio_RechazaPorFaltaDeCambiosEfectivos() {
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("4000004")).thenReturn(Optional.of(dirA));

                EjecutarReasignacionRequestDTO dto = EjecutarReasignacionRequestDTO.builder()
                                .filas(List.of(ReasignacionFilaDTO.builder().codigoSie("80730091")
                                                .ciDirectorNuevo("4000004").build()))
                                .gestion(2026)
                                .tipoAsignacion("MASIVA_ARCHIVO")
                                .observaciones("Ratificación sin cambios")
                                .build();

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> reasignacionService.ejecutarReasignacion(dto, 1));

                assertTrue(ex.getMessage().toLowerCase().contains("no existen cambios efectivos"));
                verify(relevoCustodiaRepository, never()).save(any());
                verify(historialAsignacionDirectorRepository, never()).save(any());
                assertEquals(4, ue1.getUsuarioDirectorTitularActual());
        }

        @Test
        void testEjecutarReasignacion_RotacionCruzadaAtomica_Exitoso() {
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirB));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("4000004")).thenReturn(Optional.of(dirA));
                when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(4L);
                when(activoFijoRepository.contarActivosCustodioEnUe(7, 2)).thenReturn(8L);

                when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue1));
                when(unidadEducativaRepository.findById(2)).thenReturn(Optional.of(ue2));

                RelevoCustodia rel1 = RelevoCustodia.builder().idRelevo(101).estadoRelevo("PENDIENTE_FIRMA").build();
                RelevoCustodia rel2 = RelevoCustodia.builder().idRelevo(102).estadoRelevo("PENDIENTE_FIRMA").build();
                when(relevoCustodiaRepository.save(any(RelevoCustodia.class))).thenReturn(rel1).thenReturn(rel2);

                List<ReasignacionFilaDTO> filas = List.of(
                                ReasignacionFilaDTO.builder().codigoSie("80730091").ciDirectorNuevo("7000007").build(),
                                ReasignacionFilaDTO.builder().codigoSie("80730092").ciDirectorNuevo("4000004").build());

                EjecutarReasignacionRequestDTO dto = EjecutarReasignacionRequestDTO.builder()
                                .filas(filas)
                                .gestion(2026)
                                .tipoAsignacion("MASIVA_ARCHIVO")
                                .build();

                EjecutarReasignacionResponseDTO res = reasignacionService.ejecutarReasignacion(dto, 1);

                assertEquals(2, res.getTotalReasignados());
                assertEquals(2, res.getTotalRelevosCreados());
                assertEquals(7, ue1.getUsuarioDirectorTitularActual());
                assertEquals(4, ue2.getUsuarioDirectorTitularActual());
        }

        @Test
        void testEjecutarReasignacion_UsuarioRolNoUbm_ThrowsSecurityException() {
                Usuario operadorDme = new Usuario();
                operadorDme.setIdUsuario(3);
                operadorDme.setRol(3); // DME no autorizado para reasignación (solo UBM Rol 1)

                when(usuarioRepository.findById(3)).thenReturn(Optional.of(operadorDme));

                EjecutarReasignacionRequestDTO dto = EjecutarReasignacionRequestDTO.builder()
                                .filas(List.of(ReasignacionFilaDTO.builder().codigoSie("80730091")
                                                .ciDirectorNuevo("7000007").build()))
                                .build();

                assertThrows(SecurityException.class, () -> reasignacionService.ejecutarReasignacion(dto, 3));
        }

        @Test
        void testValidarMasivo_RotacionCruzadaDeTresColegios_PermitidoEnEstadoFinal() {
                Usuario dirC = new Usuario();
                dirC.setIdUsuario(9);
                dirC.setRol(4);
                dirC.setCarnetIdentidad("9000009");
                dirC.setNombres("Elena");
                dirC.setApellidos("Mamani");

                UnidadEducativa ue3 = new UnidadEducativa();
                ue3.setIdUe(3);
                ue3.setCodigoSieAcademico("80730093");
                ue3.setNombreColegio("U.E. Pedro Domingo Murillo");
                ue3.setUsuarioDirectorTitularActual(9);

                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2, ue3));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirB));
                when(usuarioRepository.findById(9)).thenReturn(Optional.of(dirC));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("9000009")).thenReturn(Optional.of(dirC));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("4000004")).thenReturn(Optional.of(dirA));
                when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(5L);
                when(activoFijoRepository.contarActivosCustodioEnUe(7, 2)).thenReturn(3L);
                when(activoFijoRepository.contarActivosCustodioEnUe(9, 3)).thenReturn(2L);

                List<ReasignacionFilaDTO> filas = List.of(
                                ReasignacionFilaDTO.builder().codigoSie("80730091").ciDirectorNuevo("7000007").build(),
                                ReasignacionFilaDTO.builder().codigoSie("80730092").ciDirectorNuevo("9000009").build(),
                                ReasignacionFilaDTO.builder().codigoSie("80730093").ciDirectorNuevo("4000004").build());

                ValidacionReasignacionResponseDTO resp = reasignacionService.validarMasivo(filas);

                assertTrue(resp.isEsValidoParaEjecutar());
                assertEquals(3, resp.getTotalValidos());
                assertEquals(0, resp.getTotalErrores());
                assertTrue(resp.getFilas().stream().allMatch(ReasignacionFilaDTO::isEsCambioCruzado));
                verify(unidadEducativaRepository, never()).findByUsuarioDirectorTitularActualAndMarcaBajaFalse(any());
        }

        @Test
        void testValidarMasivo_MismoDirectorDuplicadoEnDosColegios_MarcaAmbasFilasConColegioConflicto() {
                Usuario dirLibre = new Usuario();
                dirLibre.setIdUsuario(11);
                dirLibre.setRol(4);
                dirLibre.setCarnetIdentidad("1111111");
                dirLibre.setNombres("Marco");
                dirLibre.setApellidos("Torrez");

                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirB));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("1111111"))
                                .thenReturn(Optional.of(dirLibre));
                when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(0L);
                when(activoFijoRepository.contarActivosCustodioEnUe(7, 2)).thenReturn(0L);

                List<ReasignacionFilaDTO> filas = List.of(
                                ReasignacionFilaDTO.builder().codigoSie("80730091").ciDirectorNuevo("1111111").build(),
                                ReasignacionFilaDTO.builder().codigoSie("80730092").ciDirectorNuevo("1111111").build());

                ValidacionReasignacionResponseDTO resp = reasignacionService.validarMasivo(filas);

                assertFalse(resp.isEsValidoParaEjecutar());
                assertEquals(0, resp.getTotalValidos());
                assertEquals(2, resp.getTotalErrores());

                ReasignacionFilaDTO f1 = resp.getFilas().get(0);
                ReasignacionFilaDTO f2 = resp.getFilas().get(1);
                assertEquals("ERROR", f1.getEstadoValidacion());
                assertEquals("ERROR", f2.getEstadoValidacion());
                assertTrue(f1.isDuplicadoEnLote());
                assertTrue(f2.isDuplicadoEnLote());
                assertTrue(f1.getColegiosConflicto().stream().anyMatch(c -> c.contains("80730092")));
                assertTrue(f2.getColegiosConflicto().stream().anyMatch(c -> c.contains("80730091")));
        }

        @Test
        void testParsearArchivoCsv_ConFilasValidasNoRecuperablesYUesNoMencionadas_SeparaResumenNoBloqueante() {
                ue2.setUsuarioDirectorTitularActual(null);
                UnidadEducativa ue3 = new UnidadEducativa();
                ue3.setIdUe(3);
                ue3.setCodigoSieAcademico("80730093");
                ue3.setNombreColegio("U.E. Bolívar Nocturno");

                String csv = "\uFEFFcodigo_sie,ci_director_nuevo\n"
                                + "80730091,7000007\n"
                                + "fila_sin_coma\n"
                                + "99999999,7000007\n"
                                + "80730092,\n";

                MockMultipartFile file = new MockMultipartFile(
                                "archivo", "rotacion_2026.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2, ue3));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
                when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(3L);

                ValidacionReasignacionResponseDTO res = reasignacionService.parsearYValidarArchivo(file);

                assertEquals(4, res.getTotalFilas());
                assertEquals(1, res.getTotalValidos());
                assertEquals(3, res.getTotalNoRecuperables());
                assertEquals(3, res.getFilasNoRecuperables().size());
                assertEquals(3, res.getFilasNoRecuperables().get(0).getNumeroFila());
                assertEquals(4, res.getFilasNoRecuperables().get(1).getNumeroFila());
                assertEquals(5, res.getFilasNoRecuperables().get(2).getNumeroFila());
                assertEquals(2, res.getTotalUesNoMencionadas());
                assertTrue(res.getUesNoMencionadas().stream().anyMatch(u -> u.contains("80730093")));
        }

        @Test
        void testParsearArchivoXlsx_SinCabeceraYConFilaIncompleta_ReportaNumeroFilaYMotivo() throws Exception {
                ue2.setUsuarioDirectorTitularActual(null);
                byte[] xlsxBytes;
                try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                        Sheet sheet = wb.createSheet("Datos");
                        Row r0 = sheet.createRow(0);
                        r0.createCell(0).setCellValue("80730091");
                        r0.createCell(1).setCellValue("7000007");
                        Row r1 = sheet.createRow(1);
                        r1.createCell(0).setCellValue("80730092");
                        r1.createCell(1).setCellValue("");
                        wb.write(out);
                        xlsxBytes = out.toByteArray();
                }

                MockMultipartFile file = new MockMultipartFile(
                                "archivo", "rotacion.xlsx",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                xlsxBytes);

                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
                when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(0L);

                ValidacionReasignacionResponseDTO res = reasignacionService.parsearYValidarArchivo(file);

                assertEquals(2, res.getTotalFilas());
                assertEquals(1, res.getTotalValidos());
                assertEquals(1, res.getTotalNoRecuperables());
                assertEquals(1, res.getFilas().get(0).getNumeroFila());
                assertEquals(2, res.getFilasNoRecuperables().get(0).getNumeroFila());
                assertTrue(res.getFilasNoRecuperables().get(0).getMensaje().contains("cédula de identidad"));
        }

        @Test
        void testEjecutarReasignacion_ConRelevoAbiertoEnUe_BloqueaReasignacion() {
                ue2.setUsuarioDirectorTitularActual(null);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(
                                1, List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM")))
                                .thenReturn(true);

                EjecutarReasignacionRequestDTO dto = EjecutarReasignacionRequestDTO.builder()
                                .filas(List.of(ReasignacionFilaDTO.builder().codigoSie("80730091")
                                                .ciDirectorNuevo("7000007").build()))
                                .gestion(2026)
                                .tipoAsignacion("INTERFAZ_INDIVIDUAL")
                                .build();

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> reasignacionService.ejecutarReasignacion(dto, 1));

                assertTrue(ex.getMessage().toLowerCase().contains("relevo de custodia abierto"));
                verify(relevoCustodiaRepository, never()).save(any(RelevoCustodia.class));
                verify(historialAsignacionDirectorRepository, never()).save(any(HistorialAsignacionDirector.class));
        }

        @Test
        void testParsearArchivoCsv_ConCiNoRegistradoYSieValido_ExponeCiNoRegistradoYDatosUeEnFilasNoRecuperables() {
                String csv = "codigo_sie,ci_director_nuevo\n80730091,8888888\n";
                MockMultipartFile file = new MockMultipartFile(
                                "archivo", "alta_director.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("8888888")).thenReturn(Optional.empty());
                when(usuarioRepository.existsByCarnetIdentidad("8888888")).thenReturn(false);

                ValidacionReasignacionResponseDTO res = reasignacionService.parsearYValidarArchivo(file);

                assertEquals(1, res.getTotalNoRecuperables());
                assertEquals(1, res.getFilasNoRecuperables().size());
                ReasignacionFilaDTO nr = res.getFilasNoRecuperables().get(0);
                assertTrue(nr.isCiNoRegistrado());
                assertEquals("CI_NO_REGISTRADO", nr.getMotivoError());
                assertEquals(1, nr.getIdUe());
                assertEquals("U.E. Copacabana", nr.getNombreColegio());
                assertEquals("8888888", nr.getCiDirectorNuevo());
                assertEquals(2, nr.getNumeroFila());
        }

        @Test
        void testValidarMasivo_DirectorInactivoYRolNoDirector_DistingueMotivoErrorYCiNoRegistradoFalse() {
                Usuario secretaria = new Usuario();
                secretaria.setIdUsuario(15);
                secretaria.setRol(5);
                secretaria.setCarnetIdentidad("6666666");
                secretaria.setNombres("Lucia");
                secretaria.setApellidos("Perez");

                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirB));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("5555555")).thenReturn(Optional.empty());
                when(usuarioRepository.existsByCarnetIdentidad("5555555")).thenReturn(true);
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("6666666"))
                                .thenReturn(Optional.of(secretaria));

                List<ReasignacionFilaDTO> filas = List.of(
                                ReasignacionFilaDTO.builder().codigoSie("80730091").ciDirectorNuevo("5555555").build(),
                                ReasignacionFilaDTO.builder().codigoSie("80730092").ciDirectorNuevo("6666666").build());

                ValidacionReasignacionResponseDTO res = reasignacionService.validarMasivo(filas);

                assertEquals(2, res.getTotalNoRecuperables());
                ReasignacionFilaDTO fInactivo = res.getFilas().get(0);
                assertFalse(fInactivo.isCiNoRegistrado());
                assertEquals("DIRECTOR_INACTIVO", fInactivo.getMotivoError());

                ReasignacionFilaDTO fRol = res.getFilas().get(1);
                assertFalse(fRol.isCiNoRegistrado());
                assertEquals("ROL_NO_DIRECTOR", fRol.getMotivoError());
        }

        @Test
        void testValidarMasivo_UeConRelevoAbierto_MarcaErrorRelevoAbierto() {
                ue2.setUsuarioDirectorTitularActual(null);
                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(
                                1, List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM"))).thenReturn(true);

                ValidacionReasignacionResponseDTO res = reasignacionService.validarMasivo(List.of(
                                ReasignacionFilaDTO.builder().codigoSie("80730091").ciDirectorNuevo("7000007")
                                                .build()));

                assertFalse(res.isEsValidoParaEjecutar());
                assertEquals(1, res.getTotalErrores());
                ReasignacionFilaDTO fila = res.getFilas().get(0);
                assertEquals("ERROR", fila.getEstadoValidacion());
                assertEquals("RELEVO_ABIERTO", fila.getMotivoError());
                assertTrue(fila.getMensaje().toLowerCase().contains("relevo de custodia abierto"));
        }

        @Test
        void testEjecutarReasignacion_UsuarioUbmInactivo_LanzaSecurityException() {
                ubm.setMarcaBaja(true);
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));

                EjecutarReasignacionRequestDTO dto = EjecutarReasignacionRequestDTO.builder()
                                .filas(List.of(ReasignacionFilaDTO.builder().codigoSie("80730091")
                                                .ciDirectorNuevo("7000007").build()))
                                .build();

                assertThrows(SecurityException.class, () -> reasignacionService.ejecutarReasignacion(dto, 1));
                verify(unidadEducativaRepository, never()).save(any());
        }

        @Test
        void testEjecutarReasignacion_ConActivos_ConservaUeSalienteEnviaNotificacionesYBitacoraLegible() {
                ue2.setUsuarioDirectorTitularActual(null);
                dirA.setUnidadEducativa(ue1);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirB));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
                when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(9L);
                when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue1));
                when(relevoCustodiaRepository.save(any(RelevoCustodia.class))).thenAnswer(inv -> {
                        RelevoCustodia r = inv.getArgument(0);
                        r.setIdRelevo(205);
                        return r;
                });
                when(historialAsignacionDirectorRepository.save(any(HistorialAsignacionDirector.class)))
                                .thenAnswer(inv -> {
                                        HistorialAsignacionDirector h = inv.getArgument(0);
                                        h.setIdAsignacion(305);
                                        return h;
                                });

                EjecutarReasignacionRequestDTO dto = EjecutarReasignacionRequestDTO.builder()
                                .filas(List.of(ReasignacionFilaDTO.builder().codigoSie("80730091")
                                                .ciDirectorNuevo("7000007").build()))
                                .tipoAsignacion("MASIVA_ARCHIVO")
                                .build();

                EjecutarReasignacionResponseDTO res = reasignacionService.ejecutarReasignacion(dto, 1);

                assertEquals(1, res.getTotalReasignados());
                assertEquals(1, res.getTotalRelevosCreados());
                assertNotNull(dirA.getUnidadEducativa());
                assertEquals(1, dirA.getUnidadEducativa().getIdUe());

                ArgumentCaptor<NotificacionCreateDTO> notifCaptor = ArgumentCaptor
                                .forClass(NotificacionCreateDTO.class);
                verify(notificacionService, org.mockito.Mockito.times(2)).crearNotificacion(notifCaptor.capture());
                List<Integer> destinos = notifCaptor.getAllValues().stream()
                                .map(NotificacionCreateDTO::getUsuarioDestino).toList();
                assertTrue(destinos.contains(7));
                assertTrue(destinos.contains(4));

                ArgumentCaptor<BitacoraCreateDTO> bitCaptor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
                verify(bitacoraAuditoriaService).registrarEvento(bitCaptor.capture());
                assertEquals("REASIGNACION_MASIVA_DIRECTORES", bitCaptor.getValue().getAccionRealizada());
                assertEquals("historial_asignacion_directores", bitCaptor.getValue().getTablaAfectada());
                assertEquals(305, bitCaptor.getValue().getIdRegistroAfectado());
                assertTrue(bitCaptor.getValue().getDetalleCambio().contains("Reasignación masiva de directores"));
        }

        @Test
        void testEjecutarReasignacion_SinActivos_DesvinculaSalienteYNotifica() {
                ue2.setUsuarioDirectorTitularActual(null);
                dirA.setUnidadEducativa(ue1);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirB));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
                when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(0L);
                when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue1));

                EjecutarReasignacionRequestDTO dto = EjecutarReasignacionRequestDTO.builder()
                                .filas(List.of(ReasignacionFilaDTO.builder().codigoSie("80730091")
                                                .ciDirectorNuevo("7000007").build()))
                                .tipoAsignacion("INTERFAZ_INDIVIDUAL")
                                .build();

                EjecutarReasignacionResponseDTO res = reasignacionService.ejecutarReasignacion(dto, 1);

                assertEquals(1, res.getTotalReasignados());
                assertEquals(0, res.getTotalRelevosCreados());
                assertEquals(1, res.getTotalSinRelevo());
                org.junit.jupiter.api.Assertions.assertNull(dirA.getUnidadEducativa());
                verify(notificacionService, org.mockito.Mockito.times(2))
                                .crearNotificacion(any(NotificacionCreateDTO.class));
        }

        @Test
        void testParsearArchivoCsv_BomPuntoYComaTabYColumnasDesplazadasPorCabecera() {
                byte[] plantillaCsv = reasignacionService.generarPlantillaCsv();
                String plantillaTexto = new String(plantillaCsv, StandardCharsets.UTF_8);
                assertTrue(plantillaTexto.startsWith("\uFEFF"), "La plantilla CSV debe incluir BOM UTF-8");

                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirB));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("4000004")).thenReturn(Optional.of(dirA));
                when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(2L);
                when(activoFijoRepository.contarActivosCustodioEnUe(7, 2)).thenReturn(0L);

                // 1) CSV con BOM UTF-8, punto y coma y columnas desplazadas (nro;nombre;codigo_sie;ci_director_nuevo)
                String csvDesplazado = "\uFEFFnro;nombre;codigo_sie;ci_director_nuevo\n"
                                + "1;\"U.E. Copacabana; Mañana\";80730091;7000007\n"
                                + "2;\"U.E. Simón Bolívar\";80730092;4000004\n";
                MockMultipartFile fileSemi = new MockMultipartFile(
                                "archivo", "rotacion_puntoycoma.csv", "text/csv",
                                csvDesplazado.getBytes(StandardCharsets.UTF_8));

                ValidacionReasignacionResponseDTO resSemi = reasignacionService.parsearYValidarArchivo(fileSemi);
                assertTrue(resSemi.isEsValidoParaEjecutar());
                assertEquals(2, resSemi.getTotalValidos());
                assertEquals(0, resSemi.getTotalErrores());
                assertTrue(resSemi.getFilas().stream().allMatch(ReasignacionFilaDTO::isEsCambioCruzado));

                // 2) CSV delimitado por tabulador (\t) con cabecera con tildes
                String tsv = "Código SIE\tCédula Director\n80730091\t7000007\n80730092\t4000004\n";
                MockMultipartFile fileTsv = new MockMultipartFile(
                                "archivo", "rotacion_tab.csv", "text/csv",
                                tsv.getBytes(StandardCharsets.UTF_8));

                ValidacionReasignacionResponseDTO resTsv = reasignacionService.parsearYValidarArchivo(fileTsv);
                assertTrue(resTsv.isEsValidoParaEjecutar());
                assertEquals(2, resTsv.getTotalValidos());
        }

        @Test
        void testParsearArchivoXlsx_FormulasSeparadoresMilesNotacionCientificaYPrimeraFilaSinCabecera() throws Exception {
                byte[] xlsxBytes;
                try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                        // Hoja 0 vacía para verificar selección automática de primera hoja con datos
                        wb.createSheet("Vacia");
                        Sheet sheet = wb.createSheet("Rotacion");
                        Row h = sheet.createRow(0);
                        h.createCell(0).setCellValue("Nro");
                        h.createCell(1).setCellValue("Nombre Colegio");
                        h.createCell(2).setCellValue("Código SIE");
                        h.createCell(3).setCellValue("CI Director Nuevo");

                        Row r1 = sheet.createRow(1);
                        r1.createCell(0).setCellValue(1);
                        r1.createCell(1).setCellValue("Copacabana");
                        r1.createCell(2).setCellFormula("80730090+1");
                        r1.createCell(3).setCellValue("7,000,007");

                        Row r2 = sheet.createRow(2);
                        r2.createCell(0).setCellValue(2);
                        r2.createCell(1).setCellValue("Bolívar");
                        r2.createCell(2).setCellValue("8.0730092E+07");
                        r2.createCell(3).setCellValue("4.000.004");

                        wb.write(out);
                        xlsxBytes = out.toByteArray();
                }

                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirB));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("4000004")).thenReturn(Optional.of(dirA));
                when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(1L);
                when(activoFijoRepository.contarActivosCustodioEnUe(7, 2)).thenReturn(1L);

                MockMultipartFile file = new MockMultipartFile(
                                "archivo", "rotacion_formulas.xlsx",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                xlsxBytes);

                ValidacionReasignacionResponseDTO res = reasignacionService.parsearYValidarArchivo(file);
                assertTrue(res.isEsValidoParaEjecutar());
                assertEquals(2, res.getTotalValidos());
                assertEquals("80730091", res.getFilas().get(0).getCodigoSie());
                assertEquals("7000007", res.getFilas().get(0).getCiDirectorNuevo());
                assertEquals("80730092", res.getFilas().get(1).getCodigoSie());
                assertEquals("4000004", res.getFilas().get(1).getCiDirectorNuevo());

                // Archivo sin cabecera cuya primera fila tiene texto con dígitos (no debe descartarse como cabecera)
                String csvSinHeader = "80730091,7000007\n80730092,4000004\n";
                MockMultipartFile fileSinHeader = new MockMultipartFile(
                                "archivo", "sin_header.csv", "text/csv",
                                csvSinHeader.getBytes(StandardCharsets.UTF_8));
                ValidacionReasignacionResponseDTO resSinHeader = reasignacionService.parsearYValidarArchivo(fileSinHeader);
                assertEquals(2, resSinHeader.getTotalFilas());
                assertEquals(2, resSinHeader.getTotalValidos());
        }

        @Test
        void testEjecutarReasignacion_RotacionCruzadaTresColegiosConActivosYIpRealEnBitacora() {
                Usuario dirC = new Usuario();
                dirC.setIdUsuario(9);
                dirC.setRol(4);
                dirC.setCarnetIdentidad("9000009");
                dirC.setNombres("Elena");
                dirC.setApellidos("Mamani");

                UnidadEducativa ue3 = new UnidadEducativa();
                ue3.setIdUe(3);
                ue3.setCodigoSieAcademico("80730093");
                ue3.setNombreColegio("U.E. Pedro Domingo Murillo");
                ue3.setUsuarioDirectorTitularActual(9);
                dirC.setUnidadEducativa(ue3);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2, ue3));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirB));
                when(usuarioRepository.findById(9)).thenReturn(Optional.of(dirC));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("9000009")).thenReturn(Optional.of(dirC));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("4000004")).thenReturn(Optional.of(dirA));
                when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(6L);
                when(activoFijoRepository.contarActivosCustodioEnUe(7, 2)).thenReturn(3L);
                when(activoFijoRepository.contarActivosCustodioEnUe(9, 3)).thenReturn(0L);
                when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue1));
                when(unidadEducativaRepository.findById(2)).thenReturn(Optional.of(ue2));
                when(unidadEducativaRepository.findById(3)).thenReturn(Optional.of(ue3));
                when(relevoCustodiaRepository.save(any(RelevoCustodia.class))).thenAnswer(inv -> {
                        RelevoCustodia r = inv.getArgument(0);
                        r.setIdRelevo(r.getUnidadEducativa().getIdUe() * 100);
                        return r;
                });

                EjecutarReasignacionRequestDTO dto = EjecutarReasignacionRequestDTO.builder()
                                .filas(List.of(
                                                ReasignacionFilaDTO.builder().codigoSie("80730091").ciDirectorNuevo("7000007")
                                                                .estadoValidacion("ERROR").mensaje("Residual ignorado").build(),
                                                ReasignacionFilaDTO.builder().codigoSie("80730092").ciDirectorNuevo("9000009").build(),
                                                ReasignacionFilaDTO.builder().codigoSie("80730093").ciDirectorNuevo("4000004").build()))
                                .gestion(2026)
                                .tipoAsignacion("MASIVA_ARCHIVO")
                                .build();

                EjecutarReasignacionResponseDTO res = reasignacionService.ejecutarReasignacion(dto, 1, "190.181.45.99");

                assertEquals(3, res.getTotalReasignados());
                assertEquals(2, res.getTotalRelevosCreados());
                assertEquals(1, res.getTotalSinRelevo());
                assertEquals(7, ue1.getUsuarioDirectorTitularActual());
                assertEquals(9, ue2.getUsuarioDirectorTitularActual());
                assertEquals(4, ue3.getUsuarioDirectorTitularActual());
                assertEquals(1, dirB.getUnidadEducativa().getIdUe());
                assertEquals(2, dirC.getUnidadEducativa().getIdUe());
                assertEquals(3, dirA.getUnidadEducativa().getIdUe());

                ArgumentCaptor<BitacoraCreateDTO> bitCaptor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
                verify(bitacoraAuditoriaService).registrarEvento(bitCaptor.capture());
                assertEquals("190.181.45.99", bitCaptor.getValue().getIpOrigen());
        }

        @Test
        void testValidarMasivo_RotacionCruzadaConRelevoAbiertoEnUeA_ExplicaBloqueoEnUeBSinMensajeConfuso() {
                when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                                .thenReturn(List.of(ue1, ue2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirB));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
                when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("4000004")).thenReturn(Optional.of(dirA));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(
                                1, List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM"))).thenReturn(true);
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(
                                2, List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM"))).thenReturn(false);
                when(activoFijoRepository.contarActivosCustodioEnUe(7, 2)).thenReturn(2L);

                List<ReasignacionFilaDTO> filas = List.of(
                                ReasignacionFilaDTO.builder().codigoSie("80730091").ciDirectorNuevo("7000007").build(),
                                ReasignacionFilaDTO.builder().codigoSie("80730092").ciDirectorNuevo("4000004").build());

                ValidacionReasignacionResponseDTO res = reasignacionService.validarMasivo(filas);

                assertFalse(res.isEsValidoParaEjecutar());
                assertEquals(2, res.getTotalErrores());
                ReasignacionFilaDTO fUe1 = res.getFilas().get(0);
                ReasignacionFilaDTO fUe2 = res.getFilas().get(1);
                assertEquals("RELEVO_ABIERTO", fUe1.getMotivoError());
                assertEquals("BLOQUEADO_POR_RELEVO_EN_ROTACION", fUe2.getMotivoError());
                assertTrue(fUe2.getMensaje().toLowerCase().contains("relevo de custodia abierto"));
                assertTrue(fUe2.getMensaje().contains("80730091"));
        }
}
