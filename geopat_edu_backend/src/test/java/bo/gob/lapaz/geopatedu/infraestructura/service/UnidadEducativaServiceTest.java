package bo.gob.lapaz.geopatedu.infraestructura.service;

import bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaCreateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaDTO;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UnidadEducativaServiceTest {

    @Mock
    private UnidadEducativaRepository unidadEducativaRepository;

    @Mock
    private SieInfraestructuraRepository sieInfraestructuraRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private UnidadEducativaServiceImpl unidadEducativaService;

    @Test
    void testRegistrarUnidadEducativa_Success() {
        UnidadEducativaCreateDTO dto = UnidadEducativaCreateDTO.builder()
                .idSieInfraestructura(1)
                .nombreColegio("Colegio Bolivar")
                .codigoSieAcademico("80730001")
                .turno(101)
                .nivelEducativo(201)
                .cantidadEstudiantes(420)
                .usuarioCreacion(1)
                .build();

        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setCodigoSieInfraestructura("SIE-001");
        infra.setNombreEdificio("Edificio Bolivar");

        when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730001")).thenReturn(Optional.empty());
        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
        when(unidadEducativaRepository.save(any(UnidadEducativa.class))).thenAnswer(invocation -> {
            UnidadEducativa ue = invocation.getArgument(0);
            ue.setIdUe(100);
            return ue;
        });

        UnidadEducativaDTO result = unidadEducativaService.registrarUnidadEducativa(dto);

        assertNotNull(result);
        assertEquals(100, result.getIdUe());
        assertEquals("Colegio Bolivar", result.getNombreColegio());
        assertEquals("80730001", result.getCodigoSieAcademico());
        verify(unidadEducativaRepository).save(any(UnidadEducativa.class));
    }

    @Test
    void testRegistrarUnidadEducativa_Duplicate_ThrowsException() {
        UnidadEducativaCreateDTO dto = UnidadEducativaCreateDTO.builder()
                .codigoSieAcademico("80730001")
                .build();

        when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730001"))
                .thenReturn(Optional.of(new UnidadEducativa()));

        assertThrows(IllegalArgumentException.class, () -> unidadEducativaService.registrarUnidadEducativa(dto));
    }

    @Test
    void testListarTodasActivas() {
        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(1);
        ue.setNombreColegio("Colegio Sucre");
        ue.setCodigoSieAcademico("80730002");
        ue.setCantidadEstudiantes(300);

        when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc()).thenReturn(List.of(ue));

        List<UnidadEducativaDTO> list = unidadEducativaService.listarTodasActivas();
        assertEquals(1, list.size());
        assertEquals("Colegio Sucre", list.get(0).getNombreColegio());
    }

    @Test
    void testListarPorInfraestructura() {
        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(2);
        ue.setNombreColegio("Colegio Murillo");
        ue.setCodigoSieAcademico("80730003");

        when(unidadEducativaRepository.findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(1))
                .thenReturn(List.of(ue));

        List<UnidadEducativaDTO> list = unidadEducativaService.listarPorInfraestructura(1);
        assertEquals(1, list.size());
        assertEquals("Colegio Murillo", list.get(0).getNombreColegio());
    }

    @Test
    void testActualizarMatricula_Success() {
        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(5);
        ue.setCantidadEstudiantes(300);
        ue.setMarcaBaja(false);

        when(unidadEducativaRepository.findById(5)).thenReturn(Optional.of(ue));
        when(unidadEducativaRepository.save(any(UnidadEducativa.class))).thenAnswer(i -> i.getArgument(0));

        UnidadEducativaDTO res = unidadEducativaService.actualizarMatricula(5, 450, 2);

        assertNotNull(res);
        assertEquals(450, res.getCantidadEstudiantes());
        verify(unidadEducativaRepository).save(ue);
    }

    @Test
    void testActualizarMatricula_NegativeStudents_ThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> unidadEducativaService.actualizarMatricula(5, -10, 2));
    }
}

