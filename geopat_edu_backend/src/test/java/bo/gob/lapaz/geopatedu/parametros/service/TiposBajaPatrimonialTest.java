package bo.gob.lapaz.geopatedu.parametros.service;

import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.CatalogoBienRepository;
import bo.gob.lapaz.geopatedu.parametros.dto.TipoBajaDTO;
import bo.gob.lapaz.geopatedu.parametros.entity.Concepto;
import bo.gob.lapaz.geopatedu.parametros.repository.ConceptoRepository;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TiposBajaPatrimonialTest {

    @Mock
    private ConceptoRepository conceptoRepository;

    @Mock
    private CatalogoBienRepository catalogoBienRepository;

    @Mock
    private ActivoFijoRepository activoFijoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private ConceptoServiceImpl conceptoService;

    private Usuario crearUsuario(Integer id, Integer rol) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setRol(rol);
        u.setMarcaBaja(false);
        return u;
    }

    @Test
    void testListarTiposBaja_RetornaListaConConteoActivos() {
        Concepto c1 = new Concepto();
        c1.setConceptoId(84);
        c1.setGrupoId(17);
        c1.setCodigo(1);
        c1.setDescripcion("Deterioro o Desgaste Irreparable");
        c1.setMarcaBaja(false);

        when(conceptoRepository.findByGrupoIdAndMarcaBajaFalseOrderByCodigoAsc(17)).thenReturn(List.of(c1));
        when(activoFijoRepository.countByTipoBaja(1)).thenReturn(5L);

        List<TipoBajaDTO> lista = conceptoService.listarTiposBaja();
        assertEquals(1, lista.size());
        assertEquals(84, lista.get(0).getConceptoId());
        assertEquals(1, lista.get(0).getCodigo());
        assertEquals("Deterioro o Desgaste Irreparable", lista.get(0).getDescripcion());
        assertEquals(5L, lista.get(0).getTotalActivosConTipoBaja());
    }

    @Test
    void testCrearYEditarTipoBaja_Rol1AdminUbm_CodigoCorrelativo7YEdicionDescripcion() {
        Usuario admin = crearUsuario(1, 1);
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));
        when(conceptoRepository.existsByGrupoIdAndDescripcionIgnoreCaseAndMarcaBajaFalse(17, "Transferencia a Otra Entidad"))
                .thenReturn(false);
        when(conceptoRepository.findMaxCodigoByGrupoId(17)).thenReturn(6);
        when(conceptoRepository.save(any(Concepto.class))).thenAnswer(inv -> {
            Concepto c = inv.getArgument(0);
            if (c.getConceptoId() == null) c.setConceptoId(90);
            return c;
        });
        when(activoFijoRepository.countByTipoBaja(7)).thenReturn(0L);

        TipoBajaDTO creado = conceptoService.crearTipoBaja("  Transferencia a Otra Entidad  ", 1);
        assertEquals(90, creado.getConceptoId());
        assertEquals(7, creado.getCodigo());
        assertEquals("Transferencia a Otra Entidad", creado.getDescripcion());

        Concepto existente = new Concepto();
        existente.setConceptoId(90);
        existente.setGrupoId(17);
        existente.setCodigo(7);
        existente.setDescripcion("Transferencia a Otra Entidad");
        existente.setMarcaBaja(false);

        when(conceptoRepository.findById(90)).thenReturn(Optional.of(existente));
        when(conceptoRepository.existsByGrupoIdAndDescripcionIgnoreCaseAndConceptoIdNotAndMarcaBajaFalse(
                17, "Transferencia Definitiva Externa", 90)).thenReturn(false);

        TipoBajaDTO actualizado = conceptoService.actualizarTipoBaja(90, "Transferencia Definitiva Externa", 1);
        assertEquals(7, actualizado.getCodigo());
        assertEquals("Transferencia Definitiva Externa", actualizado.getDescripcion());
    }

    @Test
    void testCrearTipoBaja_DuplicadoOVacio_LanzaIllegalArgumentException() {
        Usuario admin = crearUsuario(1, 1);
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(admin));

        assertThrows(IllegalArgumentException.class, () -> conceptoService.crearTipoBaja("   ", 1));
        assertThrows(IllegalArgumentException.class, () -> conceptoService.crearTipoBaja("AB", 1));

        when(conceptoRepository.existsByGrupoIdAndDescripcionIgnoreCaseAndMarcaBajaFalse(17, "Robo o Hurto"))
                .thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> conceptoService.crearTipoBaja("Robo o Hurto", 1));
    }

    @Test
    void testCrearYEditarTipoBaja_Roles2A6_LanzaSecurityException() {
        for (int rol : List.of(2, 3, 4, 5, 6)) {
            int id = 100 + rol;
            when(usuarioRepository.findById(id)).thenReturn(Optional.of(crearUsuario(id, rol)));
            assertThrows(SecurityException.class, () -> conceptoService.crearTipoBaja("Motivo Prohibido", id));
            assertThrows(SecurityException.class, () -> conceptoService.actualizarTipoBaja(84, "Edit Prohibido", id));
        }
    }
}
