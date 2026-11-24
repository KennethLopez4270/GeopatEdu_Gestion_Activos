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
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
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
        ubm.setRol(3); // Rol 3 DME autorizado para reasignación
        ubm.setNombres("Director");
        ubm.setApellidos("DME");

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
        when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730091")).thenReturn(Optional.of(ue1));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
        when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
        when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(10L);
        // dirB es titular en ue2, pero si ue2 está en el lote o no... comprobemos caso donde no es titular en otra
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(7)).thenReturn(Optional.empty());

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
        when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730091")).thenReturn(Optional.of(ue1));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
        when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("9999999")).thenReturn(Optional.empty());

        ReasignacionFilaDTO fila = ReasignacionFilaDTO.builder()
                .codigoSie("80730091")
                .ciDirectorNuevo("9999999")
                .build();

        ValidacionReasignacionResponseDTO resp = reasignacionService.validarMasivo(List.of(fila));

        assertFalse(resp.isEsValidoParaEjecutar());
        assertEquals(1, resp.getTotalErrores());
        assertTrue(resp.getFilas().get(0).getMensaje().contains("Director no registrado; debe registrarse primero"));
    }

    @Test
    void testValidarMasivo_CambiosCruzados_EnMismoLote_Permitido() {
        // En este lote: UE1 -> DirB, y UE2 -> DirA (rotación directa cruzada)
        when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730091")).thenReturn(Optional.of(ue1));
        when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730092")).thenReturn(Optional.of(ue2));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
        when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirB));
        when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
        when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("4000004")).thenReturn(Optional.of(dirA));
        when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(5L);
        when(activoFijoRepository.contarActivosCustodioEnUe(7, 2)).thenReturn(8L);

        // DirB es titular actual en UE2
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(7)).thenReturn(Optional.of(ue2));
        // DirA es titular actual en UE1
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(4)).thenReturn(Optional.of(ue1));

        List<ReasignacionFilaDTO> filas = List.of(
                ReasignacionFilaDTO.builder().codigoSie("80730091").ciDirectorNuevo("7000007").build(),
                ReasignacionFilaDTO.builder().codigoSie("80730092").ciDirectorNuevo("4000004").build()
        );

        ValidacionReasignacionResponseDTO resp = reasignacionService.validarMasivo(filas);

        assertTrue(resp.isEsValidoParaEjecutar());
        assertEquals(2, resp.getTotalValidos());
        assertEquals(0, resp.getTotalErrores());
        assertTrue(resp.getFilas().get(0).isEsCambioCruzado());
        assertTrue(resp.getFilas().get(1).isEsCambioCruzado());
    }

    @Test
    void testValidarMasivo_DirectorTitularFueraDelLote_Rechazado() {
        // DirB es titular en UE2, pero el lote solo contiene a UE1 -> DirB (dejando UE2 huérfana / doble titular)
        when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730091")).thenReturn(Optional.of(ue1));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
        when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
        when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(5L);
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(7)).thenReturn(Optional.of(ue2));

        List<ReasignacionFilaDTO> filas = List.of(
                ReasignacionFilaDTO.builder().codigoSie("80730091").ciDirectorNuevo("7000007").build()
        );

        ValidacionReasignacionResponseDTO resp = reasignacionService.validarMasivo(filas);

        assertFalse(resp.isEsValidoParaEjecutar());
        assertEquals(1, resp.getTotalErrores());
        assertTrue(resp.getFilas().get(0).getMensaje().contains("actualmente es titular de 'U.E. Simón Bolívar'"));
    }

    @Test
    void testEjecutarReasignacion_UeSinActivos_SinRelevoAutomatico() {
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
        when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730091")).thenReturn(Optional.of(ue1));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
        when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(7)).thenReturn(Optional.empty());
        // Saliente NO tiene activos
        when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(0L);

        when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue1));
        when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirB));

        EjecutarReasignacionRequestDTO dto = EjecutarReasignacionRequestDTO.builder()
                .filas(List.of(ReasignacionFilaDTO.builder().codigoSie("80730091").ciDirectorNuevo("7000007").build()))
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
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
        when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730091")).thenReturn(Optional.of(ue1));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
        when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(7)).thenReturn(Optional.empty());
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
                .filas(List.of(ReasignacionFilaDTO.builder().codigoSie("80730091").ciDirectorNuevo("7000007").build()))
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
        when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730091")).thenReturn(Optional.of(ue1));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
        // Director no existe
        when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("9999999")).thenReturn(Optional.empty());

        EjecutarReasignacionRequestDTO dto = EjecutarReasignacionRequestDTO.builder()
                .filas(List.of(ReasignacionFilaDTO.builder().codigoSie("80730091").ciDirectorNuevo("9999999").build()))
                .build();

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> reasignacionService.ejecutarReasignacion(dto, 1));

        assertTrue(ex.getMessage().contains("Director no registrado"));
        verify(unidadEducativaRepository, never()).save(any());
        verify(historialAsignacionDirectorRepository, never()).save(any());
    }

    @Test
    void testParsearArchivoCsv_Exitoso() {
        String csvContent = "codigo_sie,ci_director_nuevo\n80730091,7000007\n";
        MockMultipartFile file = new MockMultipartFile(
                "archivo", "reasignacion.csv", "text/csv", csvContent.getBytes(StandardCharsets.UTF_8));

        when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730091")).thenReturn(Optional.of(ue1));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
        when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
        when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(0L);
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(7)).thenReturn(Optional.empty());

        ValidacionReasignacionResponseDTO res = reasignacionService.parsearYValidarArchivo(file);

        assertNotNull(res);
        assertEquals(1, res.getTotalFilas());
        assertEquals(1, res.getTotalValidos());
    }

    @Test
    void testValidarMasivo_RatificacionMismoDirector_MarcaSinCambioYValido() {
        // En este caso, el director nuevo es el mismo que el actual (dirA con CI 4000004 en UE1)
        when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730091")).thenReturn(Optional.of(ue1));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
        when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("4000004")).thenReturn(Optional.of(dirA));

        ReasignacionFilaDTO fila = ReasignacionFilaDTO.builder()
                .codigoSie("80730091")
                .ciDirectorNuevo("4000004")
                .build();

        ValidacionReasignacionResponseDTO resp = reasignacionService.validarMasivo(List.of(fila));

        assertTrue(resp.isEsValidoParaEjecutar());
        assertEquals(0, resp.getTotalValidos());
        assertEquals(1, resp.getTotalSinCambio());
        assertEquals(0, resp.getTotalErrores());

        ReasignacionFilaDTO f = resp.getFilas().get(0);
        assertEquals("SIN_CAMBIO", f.getEstadoValidacion());
        assertFalse(f.isRequiereRelevo());
        assertEquals(0L, f.getTotalActivosCustodioSaliente());
        assertTrue(f.getMensaje().contains("Director ratificado en la misma Unidad Educativa"));
    }

    @Test
    void testEjecutarReasignacion_Ratificacion_NoCreaRelevosNiMueveTitularidad() {
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
        when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730091")).thenReturn(Optional.of(ue1));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
        when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("4000004")).thenReturn(Optional.of(dirA));

        EjecutarReasignacionRequestDTO dto = EjecutarReasignacionRequestDTO.builder()
                .filas(List.of(ReasignacionFilaDTO.builder().codigoSie("80730091").ciDirectorNuevo("4000004").build()))
                .gestion(2026)
                .tipoAsignacion("MASIVA_ARCHIVO")
                .observaciones("Ratificación sin cambios")
                .build();

        EjecutarReasignacionResponseDTO res = reasignacionService.ejecutarReasignacion(dto, 1);

        assertEquals(0, res.getTotalReasignados());
        assertEquals(0, res.getTotalRelevosCreados());
        assertEquals(0, res.getTotalSinRelevo());
        assertTrue(res.getMensaje().contains("directores ratificados exitosamente"));

        verify(relevoCustodiaRepository, never()).save(any());
        verify(historialAsignacionDirectorRepository, never()).save(any());
        assertEquals(4, ue1.getUsuarioDirectorTitularActual());
    }

    @Test
    void testEjecutarReasignacion_RotacionCruzadaAtomica_Exitoso() {
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
        when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730091")).thenReturn(Optional.of(ue1));
        when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730092")).thenReturn(Optional.of(ue2));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirA));
        when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirB));
        when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("7000007")).thenReturn(Optional.of(dirB));
        when(usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse("4000004")).thenReturn(Optional.of(dirA));
        when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(4L);
        when(activoFijoRepository.contarActivosCustodioEnUe(7, 2)).thenReturn(8L);

        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(7)).thenReturn(Optional.of(ue2));
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(4)).thenReturn(Optional.of(ue1));

        when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue1));
        when(unidadEducativaRepository.findById(2)).thenReturn(Optional.of(ue2));

        RelevoCustodia rel1 = RelevoCustodia.builder().idRelevo(101).estadoRelevo("PENDIENTE_FIRMA").build();
        RelevoCustodia rel2 = RelevoCustodia.builder().idRelevo(102).estadoRelevo("PENDIENTE_FIRMA").build();
        when(relevoCustodiaRepository.save(any(RelevoCustodia.class))).thenReturn(rel1).thenReturn(rel2);

        List<ReasignacionFilaDTO> filas = List.of(
                ReasignacionFilaDTO.builder().codigoSie("80730091").ciDirectorNuevo("7000007").build(),
                ReasignacionFilaDTO.builder().codigoSie("80730092").ciDirectorNuevo("4000004").build()
        );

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
    void testEjecutarReasignacion_UsuarioRolNoDme_ThrowsSecurityException() {
        Usuario operadorUbm = new Usuario();
        operadorUbm.setIdUsuario(2);
        operadorUbm.setRol(1); // UBM no autorizado para reasignación (solo DME Rol 3)

        when(usuarioRepository.findById(2)).thenReturn(Optional.of(operadorUbm));

        EjecutarReasignacionRequestDTO dto = EjecutarReasignacionRequestDTO.builder()
                .filas(List.of(ReasignacionFilaDTO.builder().codigoSie("80730091").ciDirectorNuevo("7000007").build()))
                .build();

        assertThrows(SecurityException.class, () -> reasignacionService.ejecutarReasignacion(dto, 2));
    }
}
