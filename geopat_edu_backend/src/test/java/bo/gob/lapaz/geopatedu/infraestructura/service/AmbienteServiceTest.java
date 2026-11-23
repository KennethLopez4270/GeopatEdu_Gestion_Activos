package bo.gob.lapaz.geopatedu.infraestructura.service;

import bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteCreateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteDTO;
import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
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

    @InjectMocks
    private AmbienteServiceImpl ambienteService;

    @Test
    void testRegistrarAmbiente_Success() {
        AmbienteCreateDTO dto = AmbienteCreateDTO.builder()
                .idSieInfraestructura(1)
                .nombreAmbiente("Aula 101")
                .tipoUso(301)
                .categoriaEspacio(401)
                .nivelEscolar(201)
                .capacidadAlumnos(35)
                .usuarioCreacion(1)
                .build();

        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setNombreEdificio("Edificio Escolar");

        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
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
    void testRegistrarAmbiente_InfraNotFound_ThrowsException() {
        AmbienteCreateDTO dto = AmbienteCreateDTO.builder()
                .idSieInfraestructura(99)
                .build();

        when(sieInfraestructuraRepository.findById(99)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> ambienteService.registrarAmbiente(dto));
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
        amb.setNivelEscolar(201);

        when(ambienteRepository.findBySieInfraestructura_IdSieInfraestructuraAndNivelEscolarAndMarcaBajaFalse(1, 201))
                .thenReturn(List.of(amb));

        List<AmbienteDTO> list = ambienteService.listarPorInfraestructuraYNivel(1, 201);
        assertEquals(1, list.size());
        assertEquals("Aula Primaria 1", list.get(0).getNombreAmbiente());
    }

    @Test
    void testDarBajaLogicaAmbiente() {
        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(10);
        amb.setMarcaBaja(false);

        when(ambienteRepository.findById(10)).thenReturn(Optional.of(amb));
        when(ambienteRepository.save(any(Ambiente.class))).thenAnswer(i -> i.getArgument(0));

        ambienteService.darBajaLogicaAmbiente(10, 3);

        assertTrue(amb.getMarcaBaja());
        assertEquals(3, amb.getUsuarioModificacion());
        verify(ambienteRepository).save(amb);
    }

    @Test
    void testRegistrarAmbiente_Exclusivo_Success() {
        AmbienteCreateDTO dto = AmbienteCreateDTO.builder()
                .idSieInfraestructura(1)
                .idUe(1)
                .nombreAmbiente("Dirección Secundaria")
                .tipoUso(1) // Exclusivo
                .categoriaEspacio(2)
                .nivelEscolar(203)
                .capacidadAlumnos(10)
                .usuarioCreacion(1)
                .build();

        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setNombreEdificio("Edificio Copacabana");

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(1);
        ue.setNombreColegio("U.E. Copacabana Secundaria");

        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
        when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue));
        when(ambienteRepository.save(any(Ambiente.class))).thenAnswer(invocation -> {
            Ambiente amb = invocation.getArgument(0);
            amb.setIdAmbiente(1);
            return amb;
        });

        AmbienteDTO result = ambienteService.registrarAmbiente(dto);

        assertNotNull(result);
        assertEquals(1, result.getIdAmbiente());
        assertEquals(1, result.getIdUe());
        assertEquals("U.E. Copacabana Secundaria", result.getNombreUnidadEducativa());
        verify(ambienteRepository).save(any(Ambiente.class));
    }

    @Test
    void testListarAmbientesVisiblesPorUnidadEducativa() {
        Ambiente ambCompartido = new Ambiente();
        ambCompartido.setIdAmbiente(2);
        ambCompartido.setNombreAmbiente("Aula 101");
        ambCompartido.setTipoUso(2);

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(1);
        ue.setNombreColegio("U.E. Copacabana");

        Ambiente ambExclusivo = new Ambiente();
        ambExclusivo.setIdAmbiente(1);
        ambExclusivo.setNombreAmbiente("Dirección");
        ambExclusivo.setTipoUso(1);
        ambExclusivo.setUnidadEducativa(ue);

        when(ambienteRepository.findAmbientesVisiblesPorUnidadEducativa(1, 1))
                .thenReturn(List.of(ambExclusivo, ambCompartido));

        List<AmbienteDTO> list = ambienteService.listarAmbientesVisiblesPorUnidadEducativa(1, 1);

        assertEquals(2, list.size());
        assertEquals(1, list.get(0).getIdUe());
        assertNull(list.get(1).getIdUe());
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
        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(1);
        SieInfraestructura sie = new SieInfraestructura();
        sie.setIdSieInfraestructura(1);
        ue.setSieInfraestructura(sie);

        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(1);
        amb.setNombreAmbiente("Aula 101");

        when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue));
        when(ambienteRepository.findAmbientesVisiblesPorUnidadEducativa(1, 1)).thenReturn(List.of(amb));

        List<AmbienteDTO> list = ambienteService.listarAmbientesVisiblesPorUnidad(1);

        assertEquals(1, list.size());
        assertEquals("Aula 101", list.get(0).getNombreAmbiente());
    }

    @Test
    void testActualizarAmbiente_PorDme_Exitoso() {
        bo.gob.lapaz.geopatedu.seguridad.entity.Usuario dme = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
        dme.setIdUsuario(3);
        dme.setRol(3); // DME autorizado

        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(10);
        ue.setNombreColegio("Colegio Copacabana");
        ue.setSieInfraestructura(infra);

        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(5);
        amb.setNombreAmbiente("Aula Antigua");
        amb.setTipoUso(1);
        amb.setCategoriaEspacio(1);
        amb.setNivelEscolar(3);
        amb.setCapacidadAlumnos(30);
        amb.setSieInfraestructura(infra);
        amb.setMarcaBaja(false);

        bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteUpdateDTO updateDTO =
                bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteUpdateDTO.builder()
                        .nombreAmbiente("Aula Modificada")
                        .tipoUso(1)
                        .idUe(10)
                        .categoriaEspacio(1)
                        .nivelEscolar(3)
                        .capacidadAlumnos(40)
                        .usuarioModificacion(3)
                        .build();

        when(usuarioRepository.findById(3)).thenReturn(Optional.of(dme));
        when(ambienteRepository.findById(5)).thenReturn(Optional.of(amb));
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
        bo.gob.lapaz.geopatedu.seguridad.entity.Usuario director = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
        director.setIdUsuario(4);
        director.setRol(4); // Rol 4 no autorizado para editar catalogo de infraestructura

        bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteUpdateDTO updateDTO =
                bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteUpdateDTO.builder()
                        .nombreAmbiente("Intento No Autorizado")
                        .usuarioModificacion(4)
                        .build();

        when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));

        assertThrows(SecurityException.class, () -> ambienteService.actualizarAmbiente(5, updateDTO));
    }

    @Test
    void testActualizarAmbiente_UsoCompartido_SeteaIdUeNull() {
        bo.gob.lapaz.geopatedu.seguridad.entity.Usuario ubm = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
        ubm.setIdUsuario(1);
        ubm.setRol(1); // UBM autorizado

        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);

        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(5);
        amb.setNombreAmbiente("Cancha Polifuncional");
        amb.setSieInfraestructura(infra);
        amb.setMarcaBaja(false);

        bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteUpdateDTO updateDTO =
                bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteUpdateDTO.builder()
                        .nombreAmbiente("Cancha Polifuncional Compartida")
                        .tipoUso(2) // Compartido
                        .idUe(999) // Se ignora y debe guardarse en null
                        .categoriaEspacio(1)
                        .nivelEscolar(4)
                        .capacidadAlumnos(100)
                        .usuarioModificacion(1)
                        .build();

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
        when(ambienteRepository.findById(5)).thenReturn(Optional.of(amb));
        when(ambienteRepository.save(any(Ambiente.class))).thenAnswer(i -> i.getArgument(0));

        AmbienteDTO result = ambienteService.actualizarAmbiente(5, updateDTO);

        assertNotNull(result);
        assertNull(result.getIdUe());
        assertEquals(2, result.getTipoUso());
    }
}

