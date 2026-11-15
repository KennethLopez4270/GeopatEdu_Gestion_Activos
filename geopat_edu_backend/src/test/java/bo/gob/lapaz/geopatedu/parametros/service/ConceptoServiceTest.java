package bo.gob.lapaz.geopatedu.parametros.service;

import bo.gob.lapaz.geopatedu.parametros.dto.ConceptoDTO;
import bo.gob.lapaz.geopatedu.parametros.entity.Concepto;
import bo.gob.lapaz.geopatedu.parametros.repository.ConceptoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConceptoServiceTest {

    @Mock
    private ConceptoRepository conceptoRepository;

    @InjectMocks
    private ConceptoServiceImpl conceptoService;

    private Concepto concepto;

    @BeforeEach
    void setUp() {
        concepto = new Concepto(1, 10, 1, "Mobiliario Escolar", false, LocalDateTime.now(), 1);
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
}

