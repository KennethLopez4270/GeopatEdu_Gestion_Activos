package bo.gob.lapaz.geopatedu.infraestructura.service;

import bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteCreateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteUpdateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AmbienteServiceTest {

    @Mock
    private AmbienteRepository ambienteRepository;

    @Mock
    private SieInfraestructuraRepository sieInfraestructuraRepository;

    @Mock
    private UnidadEducativaRepository unidadEducativaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ActivoFijoRepository activoFijoRepository;

    @Mock
    private bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService bitacoraAuditoriaService;

    @Mock
    private bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository historialMovimientoRepository;

    @InjectMocks
    private AmbienteServiceImpl ambienteService;

    private SieInfraestructura infra;
    private UnidadEducativa ue;
    private Usuario director;
    private Usuario secretaria;

    @BeforeEach
    void setUp() {
        infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setNombreEdificio("Edificio Escolar Central");

        ue = new UnidadEducativa();
        ue.setIdUe(10);
        ue.setNombreColegio("Colegio Copacabana");
        ue.setSieInfraestructura(infra);
        ue.setUsuarioDirectorTitularActual(4);
        ue.setMarcaBaja(false);

        infra.setUeResponsable(ue);

        director = new Usuario();
        director.setIdUsuario(4);
        director.setRol(4);
        director.setUnidadEducativa(ue);

        secretaria = new Usuario();
        secretaria.setIdUsuario(5);
        secretaria.setRol(5);
        secretaria.setUnidadEducativa(ue);

        org.springframework.test.util.ReflectionTestUtils.setField(
                ambienteService, "historialMovimientoRepository", historialMovimientoRepository);
    }

    @Test
    void testRegistrarAmbiente_DirectorTitular_Success() {
        AmbienteCreateDTO dto = AmbienteCreateDTO.builder()
                .idSieInfraestructura(1)
                .nombreAmbiente("Aula 101")
                .tipoUso(2) // Compartido
                .categoriaEspacio(1)
                .nivelEscolar(1)
                .capacidadAlumnos(35)
                .usuarioCreacion(4)
                .build();

        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
        when(ambienteRepository.save(any(Ambiente.class))).thenAnswer(invocation -> {
            Ambiente amb = invocation.getArgument(0);
            amb.setIdAmbiente(20);
            return amb;
        });

        AmbienteDTO result = ambienteService.registrarAmbiente(dto);

        assertNotNull(result);
        assertEquals(20, result.getIdAmbiente());
        assertEquals("Aula 101", result.getNombreAmbiente());
        assertEquals(35, result.getCapacidadAlumnos());
        verify(ambienteRepository).save(any(Ambiente.class));
    }

    @Test
    void testRegistrarAmbiente_Secretaria_Success() {
        AmbienteCreateDTO dto = AmbienteCreateDTO.builder()
                .idSieInfraestructura(1)
                .nombreAmbiente("Secretaría del Colegio")
                .tipoUso(1) // Exclusivo
                .idUe(10)
                .categoriaEspacio(1)
                .nivelEscolar(1)
                .capacidadAlumnos(5)
                .usuarioCreacion(5)
                .build();

        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
        when(usuarioRepository.findById(5)).thenReturn(Optional.of(secretaria));
        when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ue));
        when(ambienteRepository.save(any(Ambiente.class))).thenAnswer(invocation -> {
            Ambiente amb = invocation.getArgument(0);
            amb.setIdAmbiente(21);
            return amb;
        });

        AmbienteDTO result = ambienteService.registrarAmbiente(dto);

        assertNotNull(result);
        assertEquals(21, result.getIdAmbiente());
        assertEquals("Secretaría del Colegio", result.getNombreAmbiente());
        assertEquals(10, result.getIdUe());
    }

    @Test
    void testRegistrarAmbiente_RolUbm_LanzaSecurityException() {
        Usuario ubm = new Usuario();
        ubm.setIdUsuario(1);
        ubm.setRol(1); // UBM prohibido para registrar ambientes

        AmbienteCreateDTO dto = AmbienteCreateDTO.builder()
                .idSieInfraestructura(1)
                .nombreAmbiente("Aula Intento UBM")
                .usuarioCreacion(1)
                .build();

        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));

        assertThrows(SecurityException.class, () -> ambienteService.registrarAmbiente(dto));
    }

    @Test
    void testRegistrarAmbiente_RolDme_LanzaSecurityException() {
        Usuario dme = new Usuario();
        dme.setIdUsuario(3);
        dme.setRol(3); // DME prohibido para registrar ambientes

        AmbienteCreateDTO dto = AmbienteCreateDTO.builder()
                .idSieInfraestructura(1)
                .nombreAmbiente("Aula Intento DME")
                .usuarioCreacion(3)
                .build();

        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
        when(usuarioRepository.findById(3)).thenReturn(Optional.of(dme));

        assertThrows(SecurityException.class, () -> ambienteService.registrarAmbiente(dto));
    }

    @Test
    void testRegistrarAmbiente_DirectorSaliente_LanzaSecurityException() {
        Usuario saliente = new Usuario();
        saliente.setIdUsuario(9);
        saliente.setRol(4);
        saliente.setUnidadEducativa(null); // No tiene UE titular activa

        AmbienteCreateDTO dto = AmbienteCreateDTO.builder()
                .idSieInfraestructura(1)
                .nombreAmbiente("Aula Saliente")
                .usuarioCreacion(9)
                .build();

        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
        when(usuarioRepository.findById(9)).thenReturn(Optional.of(saliente));
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(9)).thenReturn(Optional.empty());

        assertThrows(SecurityException.class, () -> ambienteService.registrarAmbiente(dto));
    }

    @Test
    void testRegistrarAmbiente_OtraInfraestructura_LanzaSecurityException() {
        AmbienteCreateDTO dto = AmbienteCreateDTO.builder()
                .idSieInfraestructura(99) // Edificio ajeno
                .nombreAmbiente("Aula Otra Infra")
                .usuarioCreacion(4)
                .build();

        SieInfraestructura otraInfra = new SieInfraestructura();
        otraInfra.setIdSieInfraestructura(99);

        when(sieInfraestructuraRepository.findById(99)).thenReturn(Optional.of(otraInfra));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));

        assertThrows(SecurityException.class, () -> ambienteService.registrarAmbiente(dto));
    }

    @Test
    void testRegistrarAmbiente_InfraNotFound_ThrowsException() {
        AmbienteCreateDTO dto = AmbienteCreateDTO.builder()
                .idSieInfraestructura(99)
                .build();

        when(sieInfraestructuraRepository.findById(99)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> ambienteService.registrarAmbiente(dto));
    }

    @Test
    void testRegistrarAmbiente_Exclusivo_Success() {
        AmbienteCreateDTO dto = AmbienteCreateDTO.builder()
                .idSieInfraestructura(1)
                .idUe(10)
                .nombreAmbiente("Dirección Secundaria")
                .tipoUso(1) // Exclusivo
                .categoriaEspacio(2)
                .nivelEscolar(3)
                .capacidadAlumnos(10)
                .usuarioCreacion(4)
                .build();

        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
        when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ue));
        when(ambienteRepository.save(any(Ambiente.class))).thenAnswer(invocation -> {
            Ambiente amb = invocation.getArgument(0);
            amb.setIdAmbiente(1);
            return amb;
        });

        AmbienteDTO result = ambienteService.registrarAmbiente(dto);

        assertNotNull(result);
        assertEquals(1, result.getIdAmbiente());
        assertEquals(10, result.getIdUe());
        assertEquals("Colegio Copacabana", result.getNombreUnidadEducativa());
        verify(ambienteRepository).save(any(Ambiente.class));
    }

    @Test
    void testListarPorInfraestructura() {
        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(1);
        amb.setNombreAmbiente("Laboratorio Quimica");

        when(ambienteRepository.findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByNombreAmbienteAsc(1))
                .thenReturn(List.of(amb));

        List<AmbienteDTO> list = ambienteService.listarPorInfraestructura(1);
        assertEquals(1, list.size());
        assertEquals("Laboratorio Quimica", list.get(0).getNombreAmbiente());
    }

    @Test
    void testListarPorInfraestructuraYNivel() {
        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(2);
        amb.setNombreAmbiente("Aula Primaria 1");
        amb.setNivelEscolar(1);

        when(ambienteRepository.findBySieInfraestructura_IdSieInfraestructuraAndNivelEscolarAndMarcaBajaFalse(1, 1))
                .thenReturn(List.of(amb));

        List<AmbienteDTO> list = ambienteService.listarPorInfraestructuraYNivel(1, 1);
        assertEquals(1, list.size());
        assertEquals("Aula Primaria 1", list.get(0).getNombreAmbiente());
    }

    @Test
    void testListarAmbientesVisiblesPorUnidadEducativa() {
        Ambiente ambCompartido = new Ambiente();
        ambCompartido.setIdAmbiente(2);
        ambCompartido.setNombreAmbiente("Aula 101");
        ambCompartido.setTipoUso(2);

        Ambiente ambExclusivo = new Ambiente();
        ambExclusivo.setIdAmbiente(1);
        ambExclusivo.setNombreAmbiente("Dirección");
        ambExclusivo.setTipoUso(1);
        ambExclusivo.setUnidadEducativa(ue);

        when(ambienteRepository.findAmbientesVisiblesPorUnidadEducativa(1, 10))
                .thenReturn(List.of(ambExclusivo, ambCompartido));

        List<AmbienteDTO> list = ambienteService.listarAmbientesVisiblesPorUnidadEducativa(1, 10);

        assertEquals(2, list.size());
        AmbienteDTO dtoExcl = list.stream().filter(a -> a.getIdAmbiente().equals(1)).findFirst().orElseThrow();
        AmbienteDTO dtoComp = list.stream().filter(a -> a.getIdAmbiente().equals(2)).findFirst().orElseThrow();
        assertEquals(10, dtoExcl.getIdUe());
        assertNull(dtoComp.getIdUe());
    }

    @Test
    void testListarTodos() {
        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(1);
        amb.setNombreAmbiente("Aula General");

        when(ambienteRepository.findByMarcaBajaFalseOrderByNombreAmbienteAsc()).thenReturn(List.of(amb));

        List<AmbienteDTO> list = ambienteService.listarTodos();

        assertEquals(1, list.size());
        assertEquals("Aula General", list.get(0).getNombreAmbiente());
    }

    @Test
    void testListarAmbientesVisiblesPorUnidad() {
        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(1);
        amb.setNombreAmbiente("Aula 101");

        when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ue));
        when(ambienteRepository.findAmbientesVisiblesPorUnidadEducativa(1, 10)).thenReturn(List.of(amb));

        List<AmbienteDTO> list = ambienteService.listarAmbientesVisiblesPorUnidad(10);

        assertEquals(1, list.size());
        assertEquals("Aula 101", list.get(0).getNombreAmbiente());
    }

    @Test
    void testActualizarAmbiente_DirectorTitular_Success() {
        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(5);
        amb.setNombreAmbiente("Aula Antigua");
        amb.setTipoUso(1);
        amb.setCategoriaEspacio(1);
        amb.setNivelEscolar(3);
        amb.setCapacidadAlumnos(30);
        amb.setSieInfraestructura(infra);
        amb.setUnidadEducativa(ue);
        amb.setMarcaBaja(false);

        AmbienteUpdateDTO updateDTO = AmbienteUpdateDTO.builder()
                .nombreAmbiente("Aula Modificada")
                .tipoUso(1)
                .idUe(10)
                .categoriaEspacio(1)
                .nivelEscolar(3)
                .capacidadAlumnos(40)
                .usuarioModificacion(4)
                .build();

        when(ambienteRepository.findById(5)).thenReturn(Optional.of(amb));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
        when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ue));
        when(ambienteRepository.save(any(Ambiente.class))).thenAnswer(i -> i.getArgument(0));

        AmbienteDTO result = ambienteService.actualizarAmbiente(5, updateDTO);

        assertNotNull(result);
        assertEquals("Aula Modificada", result.getNombreAmbiente());
        assertEquals(40, result.getCapacidadAlumnos());
        assertEquals(10, result.getIdUe());
    }

    @Test
    void testActualizarAmbiente_RolNoAutorizado_LanzaSecurityException() {
        Usuario inspector = new Usuario();
        inspector.setIdUsuario(2);
        inspector.setRol(2); // Inspector GAMLP no autorizado

        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(5);
        amb.setSieInfraestructura(infra);
        amb.setMarcaBaja(false);

        AmbienteUpdateDTO updateDTO = AmbienteUpdateDTO.builder()
                .nombreAmbiente("Intento No Autorizado")
                .usuarioModificacion(2)
                .build();

        when(ambienteRepository.findById(5)).thenReturn(Optional.of(amb));
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(inspector));

        assertThrows(SecurityException.class, () -> ambienteService.actualizarAmbiente(5, updateDTO));
    }

    @Test
    void testActualizarAmbiente_RolDme_LanzaSecurityException() {
        Usuario dme = new Usuario();
        dme.setIdUsuario(3);
        dme.setRol(3); // DME no autorizado (ambientes son exclusivos de Director/Secretaria)

        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(5);
        amb.setSieInfraestructura(infra);
        amb.setMarcaBaja(false);

        AmbienteUpdateDTO updateDTO = AmbienteUpdateDTO.builder()
                .nombreAmbiente("Intento DME")
                .usuarioModificacion(3)
                .build();

        when(ambienteRepository.findById(5)).thenReturn(Optional.of(amb));
        when(usuarioRepository.findById(3)).thenReturn(Optional.of(dme));

        assertThrows(SecurityException.class, () -> ambienteService.actualizarAmbiente(5, updateDTO));
    }

    @Test
    void testActualizarAmbiente_UsoCompartido_SeteaIdUeNull() {
        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(5);
        amb.setNombreAmbiente("Cancha Polifuncional");
        amb.setTipoUso(2); // Compartido
        amb.setSieInfraestructura(infra);
        amb.setMarcaBaja(false);

        AmbienteUpdateDTO updateDTO = AmbienteUpdateDTO.builder()
                .nombreAmbiente("Cancha Polifuncional Compartida")
                .tipoUso(2) // Compartido
                .categoriaEspacio(1)
                .nivelEscolar(4)
                .capacidadAlumnos(100)
                .usuarioModificacion(4)
                .build();

        when(ambienteRepository.findById(5)).thenReturn(Optional.of(amb));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
        when(ambienteRepository.save(any(Ambiente.class))).thenAnswer(i -> i.getArgument(0));

        AmbienteDTO result = ambienteService.actualizarAmbiente(5, updateDTO);

        assertNotNull(result);
        assertNull(result.getIdUe());
        assertEquals(2, result.getTipoUso());
    }

    @Test
    void testDarBajaLogicaAmbiente_SinActivos_Exitoso() {
        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(10);
        amb.setSieInfraestructura(infra);
        amb.setTipoUso(2); // Compartido
        amb.setMarcaBaja(false);

        when(ambienteRepository.findById(10)).thenReturn(Optional.of(amb));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
        when(activoFijoRepository.countByAmbiente_IdAmbienteAndMarcaBajaFalse(10)).thenReturn(0L);
        when(ambienteRepository.save(any(Ambiente.class))).thenAnswer(i -> i.getArgument(0));

        ambienteService.darBajaLogicaAmbiente(10, 4);

        assertTrue(amb.getMarcaBaja());
        assertEquals(4, amb.getUsuarioModificacion());
        verify(ambienteRepository).save(amb);
    }

    @Test
    void testDarBajaLogicaAmbiente_ConActivosVigentes_LanzaIllegalArgumentException() {
        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(10);
        amb.setSieInfraestructura(infra);
        amb.setTipoUso(2);
        amb.setMarcaBaja(false);

        when(ambienteRepository.findById(10)).thenReturn(Optional.of(amb));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
        when(activoFijoRepository.countByAmbiente_IdAmbienteAndMarcaBajaFalse(10)).thenReturn(3L);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> ambienteService.darBajaLogicaAmbiente(10, 4));

        assertTrue(ex.getMessage().contains("3 activo(s) vigente(s) asignado(s)"));
        verify(ambienteRepository, never()).save(any(Ambiente.class));
    }

    @Test
    void testDarBajaLogicaAmbiente_RolUbm_LanzaSecurityException() {
        Usuario ubm = new Usuario();
        ubm.setIdUsuario(1);
        ubm.setRol(1); // UBM prohibido para baja de ambientes

        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(10);
        amb.setSieInfraestructura(infra);
        amb.setMarcaBaja(false);

        when(ambienteRepository.findById(10)).thenReturn(Optional.of(amb));
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));

        assertThrows(SecurityException.class, () -> ambienteService.darBajaLogicaAmbiente(10, 1));
        verify(ambienteRepository, never()).save(any(Ambiente.class));
    }

    @Test
    void testActualizarAmbiente_CambioTipoUsoConActivosVigentes_LanzaIllegalStateException() {
        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(15);
        amb.setNombreAmbiente("Aula 105");
        amb.setTipoUso(1); // Exclusivo
        amb.setSieInfraestructura(infra);
        amb.setUnidadEducativa(ue);
        amb.setMarcaBaja(false);

        AmbienteUpdateDTO dto = AmbienteUpdateDTO.builder()
                .nombreAmbiente("Aula 105")
                .tipoUso(2) // Intento de cambio a Compartido con activos adentro
                .usuarioModificacion(4)
                .build();

        when(ambienteRepository.findById(15)).thenReturn(Optional.of(amb));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
        when(activoFijoRepository.countByAmbiente_IdAmbienteAndMarcaBajaFalse(15)).thenReturn(4L);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> ambienteService.actualizarAmbiente(15, dto));
        assertTrue(ex.getMessage().contains("4 activo(s) vigente(s)"));
        verify(ambienteRepository, never()).save(any(Ambiente.class));
    }

    @Test
    void testAmbienteCompartido_PorUeNoResponsableOSinResponsable_LanzaSecurityException() {
        UnidadEducativa ueTarde = new UnidadEducativa();
        ueTarde.setIdUe(20);
        ueTarde.setNombreColegio("Colegio Copacabana Tarde");
        ueTarde.setSieInfraestructura(infra);
        ueTarde.setUsuarioDirectorTitularActual(40);
        ueTarde.setMarcaBaja(false);

        Usuario dirTarde = new Usuario();
        dirTarde.setIdUsuario(40);
        dirTarde.setRol(4);
        dirTarde.setMarcaBaja(false);
        dirTarde.setUnidadEducativa(ueTarde);

        Ambiente ambCompartido = new Ambiente();
        ambCompartido.setIdAmbiente(30);
        ambCompartido.setNombreAmbiente("Laboratorio Compartido");
        ambCompartido.setTipoUso(2);
        ambCompartido.setSieInfraestructura(infra); // Responsable es ue (id=10), NO ueTarde (id=20)
        ambCompartido.setMarcaBaja(false);

        when(ambienteRepository.findById(30)).thenReturn(Optional.of(ambCompartido));
        when(usuarioRepository.findById(40)).thenReturn(Optional.of(dirTarde));

        SecurityException exEdit = assertThrows(SecurityException.class,
                () -> ambienteService.actualizarAmbiente(30, AmbienteUpdateDTO.builder()
                        .nombreAmbiente("Intento No Responsable")
                        .usuarioModificacion(40)
                        .build()));
        assertTrue(exEdit.getMessage().contains("responsable de lo compartido"));

        assertThrows(SecurityException.class, () -> ambienteService.darBajaLogicaAmbiente(30, 40));

        // Edificio sin UE responsable asignada -> bloquea también a cualquier director
        infra.setUeResponsable(null);
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
        SecurityException exSinResp = assertThrows(SecurityException.class,
                () -> ambienteService.darBajaLogicaAmbiente(30, 4));
        assertTrue(exSinResp.getMessage().contains("UBM debe designar primero"));
    }

    @Test
    void testTotalActivosEnAmbienteDTO_YBitacoraLegibleEnCrudAmbiente() {
        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(50);
        amb.setNombreAmbiente("Aula 202");
        amb.setTipoUso(1);
        amb.setSieInfraestructura(infra);
        amb.setUnidadEducativa(ue);
        amb.setMarcaBaja(false);

        when(ambienteRepository.findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByNombreAmbienteAsc(1))
                .thenReturn(List.of(amb));
        when(activoFijoRepository.countByAmbiente_IdAmbienteAndMarcaBajaFalse(50)).thenReturn(7L);

        List<AmbienteDTO> lista = ambienteService.listarPorInfraestructura(1);
        assertEquals(1, lista.size());
        assertEquals(7L, lista.get(0).getTotalActivos());

        // Verificar bitácora legible en baja lógica
        Ambiente ambVacio = new Ambiente();
        ambVacio.setIdAmbiente(51);
        ambVacio.setNombreAmbiente("Depósito Antiguo");
        ambVacio.setTipoUso(1);
        ambVacio.setSieInfraestructura(infra);
        ambVacio.setUnidadEducativa(ue);
        ambVacio.setMarcaBaja(false);

        when(ambienteRepository.findById(51)).thenReturn(Optional.of(ambVacio));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
        when(activoFijoRepository.countByAmbiente_IdAmbienteAndMarcaBajaFalse(51)).thenReturn(0L);
        when(ambienteRepository.save(any(Ambiente.class))).thenAnswer(i -> i.getArgument(0));

        ambienteService.darBajaLogicaAmbiente(51, 4);

        org.mockito.ArgumentCaptor<bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO> captor =
                org.mockito.ArgumentCaptor.forClass(bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO.class);
        verify(bitacoraAuditoriaService).registrarEvento(captor.capture());
        assertEquals("ambientes", captor.getValue().getTablaAfectada());
        assertEquals("BAJA_AMBIENTE", captor.getValue().getAccionRealizada());
        assertEquals(51, captor.getValue().getIdRegistroAfectado());
        assertTrue(captor.getValue().getDetalleCambio().contains("Depósito Antiguo"));
    }

    @Test
    void testNombreAmbienteVacioODuplicado_RechazadoAlCrearYEditar() {
        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));

        // 1) Nombre vacío/blank al crear
        assertThrows(IllegalArgumentException.class, () -> ambienteService.registrarAmbiente(
                AmbienteCreateDTO.builder()
                        .idSieInfraestructura(1)
                        .nombreAmbiente("   ")
                        .tipoUso(2)
                        .usuarioCreacion(4)
                        .build()));

        // 2) Nombre duplicado case-insensitive al crear
        when(ambienteRepository.existsBySieInfraestructura_IdSieInfraestructuraAndNombreAmbienteIgnoreCaseAndMarcaBajaFalse(
                1, "aula 101")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> ambienteService.registrarAmbiente(
                AmbienteCreateDTO.builder()
                        .idSieInfraestructura(1)
                        .nombreAmbiente("  aula 101  ")
                        .tipoUso(2)
                        .usuarioCreacion(4)
                        .build()));

        // 3) Nombre duplicado o vacío al editar
        Ambiente ambExistente = new Ambiente();
        ambExistente.setIdAmbiente(60);
        ambExistente.setNombreAmbiente("Aula 102");
        ambExistente.setTipoUso(2);
        ambExistente.setSieInfraestructura(infra);
        ambExistente.setMarcaBaja(false);

        when(ambienteRepository.findById(60)).thenReturn(Optional.of(ambExistente));
        when(ambienteRepository.existsBySieInfraestructura_IdSieInfraestructuraAndNombreAmbienteIgnoreCaseAndMarcaBajaFalseAndIdAmbienteNot(
                1, "AULA 101", 60)).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> ambienteService.actualizarAmbiente(
                60, AmbienteUpdateDTO.builder().nombreAmbiente("   ").usuarioModificacion(4).build()));
        assertThrows(IllegalArgumentException.class, () -> ambienteService.actualizarAmbiente(
                60, AmbienteUpdateDTO.builder().nombreAmbiente("AULA 101").usuarioModificacion(4).build()));
        verify(ambienteRepository, never()).save(any());
    }

    @Test
    void testDarBajaLogicaAmbiente_BloqueadaSiExisteTramiteAbierto() {
        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(70);
        amb.setNombreAmbiente("Laboratorio Física");
        amb.setTipoUso(1);
        amb.setSieInfraestructura(infra);
        amb.setUnidadEducativa(ue);
        amb.setMarcaBaja(false);

        when(ambienteRepository.findById(70)).thenReturn(Optional.of(amb));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
        when(activoFijoRepository.countByAmbiente_IdAmbienteAndMarcaBajaFalse(70)).thenReturn(0L);
        when(historialMovimientoRepository.existsTramiteAbiertoPorAmbiente(70)).thenReturn(true);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> ambienteService.darBajaLogicaAmbiente(70, 4));
        assertTrue(ex.getMessage().contains("trámites patrimoniales abiertos"));
        verify(ambienteRepository, never()).save(any());
    }

    @Test
    void testRegistrarAmbiente_RolNoAutorizado_LanzaSecurityException() {
        Usuario admin = new Usuario();
        admin.setIdUsuario(1);
        admin.setRol(1); // UBM (ambientes escolares son gestionados por la Dirección/Secretaría del predio)

        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));

        AmbienteCreateDTO dto = AmbienteCreateDTO.builder()
                .idSieInfraestructura(1)
                .nombreAmbiente("Oficina Kardex Exclusiva")
                .tipoUso(1)
                .idUe(10)
                .usuarioCreacion(1)
                .build();

        SecurityException ex = assertThrows(SecurityException.class,
                () -> ambienteService.registrarAmbiente(dto));
        assertTrue(ex.getMessage().contains("Solo el Director de Unidad Educativa (Rol 4) o Secretaría (Rol 5) pueden gestionar ambientes escolares"));
    }

    @Test
    void testRegistrarAmbiente_ExclusivoUeDeOtraInfraestructura_LanzaSecurityException() {
        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));

        AmbienteCreateDTO dto = AmbienteCreateDTO.builder()
                .idSieInfraestructura(1)
                .nombreAmbiente("Oficina Exclusiva Invalida")
                .tipoUso(1)
                .idUe(88) // UE ajena (no es la UE 10 del director)
                .usuarioCreacion(4)
                .build();

        SecurityException ex = assertThrows(SecurityException.class,
                () -> ambienteService.registrarAmbiente(dto));
        assertTrue(ex.getMessage().contains("El ambiente es de uso exclusivo de otra Unidad Educativa"));
    }

    @Test
    void testListarAmbientesVisiblesPorUnidad_IncluyeExclusivosYCompartidos_YSeguridadCustodia() {
        ue.setUsuarioDirectorTitularActual(4);
        when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ue));

        Ambiente ambPropio = new Ambiente();
        ambPropio.setIdAmbiente(101);
        ambPropio.setNombreAmbiente("Dirección Mañana");
        ambPropio.setTipoUso(1);
        ambPropio.setUnidadEducativa(ue);
        ambPropio.setSieInfraestructura(infra);

        Ambiente ambCompartido = new Ambiente();
        ambCompartido.setIdAmbiente(102);
        ambCompartido.setNombreAmbiente("Aula 101 Compartida");
        ambCompartido.setTipoUso(2);
        ambCompartido.setSieInfraestructura(infra);

        when(ambienteRepository.findAmbientesVisiblesPorUnidadEducativa(1, 10))
                .thenReturn(List.of(ambPropio, ambCompartido));

        Ambiente ambHuerfano = new Ambiente();
        ambHuerfano.setIdAmbiente(103);
        ambHuerfano.setNombreAmbiente("Depósito Mañana");
        ambHuerfano.setTipoUso(1);
        ambHuerfano.setUnidadEducativa(null);
        ambHuerfano.setSieInfraestructura(infra);
        ambHuerfano.setMarcaBaja(false);

        bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo activoEnHuerfano = new bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo();
        activoEnHuerfano.setIdActivo(999);
        activoEnHuerfano.setAmbiente(ambHuerfano);
        activoEnHuerfano.setUsuarioCustodio(4);
        activoEnHuerfano.setMarcaBaja(false);

        when(activoFijoRepository.findByUsuarioCustodioAndMarcaBajaFalse(4))
                .thenReturn(List.of(activoEnHuerfano));

        List<AmbienteDTO> resultado = ambienteService.listarAmbientesVisiblesPorUnidad(10);

        assertEquals(3, resultado.size());
        assertTrue(resultado.stream().anyMatch(a -> a.getIdAmbiente().equals(101) && a.getTipoUso().equals(1) && Integer.valueOf(10).equals(a.getIdUe())));
        assertTrue(resultado.stream().anyMatch(a -> a.getIdAmbiente().equals(102) && a.getTipoUso().equals(2)));
        assertTrue(resultado.stream().anyMatch(a -> a.getIdAmbiente().equals(103) && a.getTipoUso().equals(1)));
    }
}
