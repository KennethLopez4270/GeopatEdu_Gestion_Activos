package bo.gob.lapaz.geopatedu.parametros.service;

import bo.gob.lapaz.geopatedu.inventario.repository.CatalogoBienRepository;
import bo.gob.lapaz.geopatedu.parametros.dto.CategoriaBienDTO;
import bo.gob.lapaz.geopatedu.parametros.dto.ConceptoDTO;
import bo.gob.lapaz.geopatedu.parametros.entity.Concepto;
import bo.gob.lapaz.geopatedu.parametros.repository.ConceptoRepository;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConceptoServiceTest {

    @Mock
    private ConceptoRepository conceptoRepository;

    @Mock
    private CatalogoBienRepository catalogoBienRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private ConceptoServiceImpl conceptoService;

    private Concepto concepto;
    private Usuario adminUbm;

    @BeforeEach
    void setUp() {
        concepto = new Concepto(1, 10, 1, "Mobiliario Escolar", false, LocalDateTime.now(), 1);
        adminUbm = new Usuario();
        adminUbm.setIdUsuario(1);
        adminUbm.setRol(1);
    }

    @Test
    void testObtenerPorGrupo() {
        when(conceptoRepository.findByGrupoIdAndMarcaBajaFalseOrderByCodigoAsc(10))
                .thenReturn(List.of(concepto));

        List<ConceptoDTO> result = conceptoService.obtenerPorGrupo(10);

        assertEquals(1, result.size());
        assertEquals("Mobiliario Escolar", result.get(0).getDescripcion());
        assertEquals(1, result.get(0).getCodigo());
        verify(conceptoRepository).findByGrupoIdAndMarcaBajaFalseOrderByCodigoAsc(10);
    }

    @Test
    void testListarCategoriasBienes_ConConteoYMarcaProtegida() {
        Concepto cat1 = new Concepto(26, 6, 1, "Mobiliario Escolar y de Oficina", false, LocalDateTime.now(), 1);
        Concepto cat8 = new Concepto(69, 6, 8, "Equipamiento Audiovisual", false, LocalDateTime.now(), 1);

        when(conceptoRepository.findByGrupoIdAndMarcaBajaFalseOrderByCodigoAsc(6))
                .thenReturn(List.of(cat1, cat8));
        when(catalogoBienRepository.countByCategoriaAndMarcaBajaFalse(1)).thenReturn(8L);
        when(catalogoBienRepository.countByCategoriaAndMarcaBajaFalse(8)).thenReturn(2L);

        List<CategoriaBienDTO> resultado = conceptoService.listarCategoriasBienes();

        assertEquals(2, resultado.size());
        assertEquals(1, resultado.get(0).getCodigo());
        assertEquals(8L, resultado.get(0).getTotalBienesCatalogo());
        assertTrue(resultado.get(0).getEsCategoriaProtegida());
        assertEquals(8, resultado.get(1).getCodigo());
        assertEquals(2L, resultado.get(1).getTotalBienesCatalogo());
        assertFalse(resultado.get(1).getEsCategoriaProtegida());
    }

    @Test
    void testCrearCategoriaBien_Rol1Ubm_AsignaCodigoCorrelativo8() {
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
        when(conceptoRepository.existsByGrupoIdAndDescripcionIgnoreCaseAndMarcaBajaFalse(6, "Equipamiento Audiovisual"))
                .thenReturn(false);
        when(conceptoRepository.findMaxCodigoByGrupoId(6)).thenReturn(7);
        when(conceptoRepository.save(any(Concepto.class))).thenAnswer(inv -> {
            Concepto c = inv.getArgument(0);
            c.setConceptoId(69);
            return c;
        });
        when(catalogoBienRepository.countByCategoriaAndMarcaBajaFalse(8)).thenReturn(0L);

        CategoriaBienDTO creada = conceptoService.crearCategoriaBien("  Equipamiento Audiovisual  ", 1);

        assertNotNull(creada);
        assertEquals(69, creada.getConceptoId());
        assertEquals(8, creada.getCodigo());
        assertEquals("Equipamiento Audiovisual", creada.getDescripcion());
        assertEquals(0L, creada.getTotalBienesCatalogo());
        assertFalse(creada.getEsCategoriaProtegida());
    }

    @Test
    void testActualizarCategoriaBien_Rol1Ubm_PreservaCodigoYActualizaDescripcion() {
        Concepto existente = new Concepto(69, 6, 8, "Equipamiento Audiovisual", false, LocalDateTime.now(), 1);

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
        when(conceptoRepository.findById(69)).thenReturn(Optional.of(existente));
        when(conceptoRepository.existsByGrupoIdAndDescripcionIgnoreCaseAndConceptoIdNotAndMarcaBajaFalse(
                6, "Equipamiento Audiovisual y Multimedia", 69)).thenReturn(false);
        when(conceptoRepository.save(any(Concepto.class))).thenAnswer(inv -> inv.getArgument(0));
        when(catalogoBienRepository.countByCategoriaAndMarcaBajaFalse(8)).thenReturn(3L);

        CategoriaBienDTO actualizada = conceptoService.actualizarCategoriaBien(
                69, "Equipamiento Audiovisual y Multimedia", 1);

        assertEquals(69, actualizada.getConceptoId());
        assertEquals(8, actualizada.getCodigo());
        assertEquals("Equipamiento Audiovisual y Multimedia", actualizada.getDescripcion());
        assertEquals(3L, actualizada.getTotalBienesCatalogo());
    }

    @Test
    void testCrearCategoriaBien_DescripcionVaciaODuplicada_LanzaIllegalArgumentException() {
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));

        assertThrows(IllegalArgumentException.class, () -> conceptoService.crearCategoriaBien("   ", 1));
        assertThrows(IllegalArgumentException.class, () -> conceptoService.crearCategoriaBien("AB", 1));

        when(conceptoRepository.existsByGrupoIdAndDescripcionIgnoreCaseAndMarcaBajaFalse(6, "juegos y material didáctico"))
                .thenReturn(true);
        assertThrows(IllegalArgumentException.class,
                () -> conceptoService.crearCategoriaBien("juegos y material didáctico", 1));
    }

    @Test
    void testActualizarCategoriaBien_DescripcionDuplicadaCaseInsensitive_LanzaIllegalArgumentException() {
        Concepto existente = new Concepto(69, 6, 8, "Equipamiento Audiovisual", false, LocalDateTime.now(), 1);

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
        when(conceptoRepository.findById(69)).thenReturn(Optional.of(existente));
        when(conceptoRepository.existsByGrupoIdAndDescripcionIgnoreCaseAndConceptoIdNotAndMarcaBajaFalse(
                6, "EQUIPAMIENTO DE EDUCACIÓN MUSICAL", 69)).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> conceptoService.actualizarCategoriaBien(69, "EQUIPAMIENTO DE EDUCACIÓN MUSICAL", 1));
    }

    @Test
    void testCrearYEditarCategoriaBien_Roles3_4_5_LanzaSecurityException() {
        for (int rol : new int[]{3, 4, 5}) {
            Usuario usuarioNoAutorizado = new Usuario();
            usuarioNoAutorizado.setIdUsuario(rol * 10);
            usuarioNoAutorizado.setRol(rol);
            when(usuarioRepository.findById(rol * 10)).thenReturn(Optional.of(usuarioNoAutorizado));

            assertThrows(SecurityException.class,
                    () -> conceptoService.crearCategoriaBien("Categoría No Autorizada", rol * 10),
                    "Rol " + rol + " debe ser rechazado al crear categoría");

            assertThrows(SecurityException.class,
                    () -> conceptoService.actualizarCategoriaBien(69, "Edición No Autorizada", rol * 10),
                    "Rol " + rol + " debe ser rechazado al editar categoría");
        }
    }
}
