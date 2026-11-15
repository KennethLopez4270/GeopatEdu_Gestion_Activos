package bo.gob.lapaz.geopatedu.infraestructura.service;

import bo.gob.lapaz.geopatedu.infraestructura.dto.DistritoMunicipalDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraCreateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.SubalcaldiaDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionGpsRequestDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionGpsResponseDTO;
import bo.gob.lapaz.geopatedu.infraestructura.entity.DistritoMunicipal;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.Subalcaldia;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.DistritoMunicipalRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SubalcaldiaRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SieInfraestructuraServiceTest {

    @Mock
    private SubalcaldiaRepository subalcaldiaRepository;

    @Mock
    private DistritoMunicipalRepository distritoMunicipalRepository;

    @Mock
    private SieInfraestructuraRepository sieInfraestructuraRepository;

    @Mock
    private UnidadEducativaRepository unidadEducativaRepository;

    @InjectMocks
    private SieInfraestructuraServiceImpl sieInfraestructuraService;

    @Test
    void testListarSubalcaldias() {
        Subalcaldia s = new Subalcaldia(1, "Centro");
        when(subalcaldiaRepository.findAllByOrderByNombreSubalcaldiaAsc()).thenReturn(List.of(s));

        List<SubalcaldiaDTO> result = sieInfraestructuraService.listarSubalcaldias();
        assertEquals(1, result.size());
        assertEquals("Centro", result.get(0).getNombreSubalcaldia());
    }

    @Test
    void testListarDistritosPorSubalcaldia() {
        Subalcaldia s = new Subalcaldia(1, "Centro");
        DistritoMunicipal d = new DistritoMunicipal(1, 1, s);
        when(distritoMunicipalRepository.findBySubalcaldia_IdSubalcaldiaOrderByNumeroDistritoAsc(1)).thenReturn(List.of(d));

        List<DistritoMunicipalDTO> result = sieInfraestructuraService.listarDistritosPorSubalcaldia(1);
        assertEquals(1, result.size());
        assertEquals(1, result.get(0).getNumeroDistrito());
        assertEquals("Centro", result.get(0).getNombreSubalcaldia());
    }

    @Test
    void testRegistrarInfraestructura_Success() {
        SieInfraestructuraCreateDTO dto = SieInfraestructuraCreateDTO.builder()
                .codigoSieInfraestructura("SIE-001")
                .nombreEdificio("Edificio Escolar Central")
                .areaPoligonoGps("POLYGON((-68.133 -16.501, -68.131 -16.501, -68.131 -16.499, -68.133 -16.499, -68.133 -16.501))")
                .idDistrito(1)
                .usuarioCreacion(1)
                .build();

        Subalcaldia s = new Subalcaldia(1, "Centro");
        DistritoMunicipal d = new DistritoMunicipal(1, 1, s);

        when(sieInfraestructuraRepository.findByCodigoSieInfraestructuraAndMarcaBajaFalse("SIE-001")).thenReturn(Optional.empty());
        when(distritoMunicipalRepository.findById(1)).thenReturn(Optional.of(d));
        when(sieInfraestructuraRepository.save(any(SieInfraestructura.class))).thenAnswer(invocation -> {
            SieInfraestructura param = invocation.getArgument(0);
            param.setIdSieInfraestructura(10);
            return param;
        });

        SieInfraestructuraDTO result = sieInfraestructuraService.registrarInfraestructura(dto);

        assertNotNull(result);
        assertEquals(10, result.getIdSieInfraestructura());
        assertEquals("SIE-001", result.getCodigoSieInfraestructura());
        assertEquals(0, result.getMatriculaMaximaTurno());
        verify(sieInfraestructuraRepository).save(any(SieInfraestructura.class));
    }

    @Test
    void testRegistrarInfraestructura_DuplicateCode_ThrowsException() {
        SieInfraestructuraCreateDTO dto = SieInfraestructuraCreateDTO.builder()
                .codigoSieInfraestructura("SIE-001")
                .build();

        when(sieInfraestructuraRepository.findByCodigoSieInfraestructuraAndMarcaBajaFalse("SIE-001"))
                .thenReturn(Optional.of(new SieInfraestructura()));

        assertThrows(IllegalArgumentException.class, () -> sieInfraestructuraService.registrarInfraestructura(dto));
    }

    @Test
    void testListarInfraestructurasActivas_CalculatesMaxEnrollment() {
        Subalcaldia sub = new Subalcaldia(1, "Centro");
        DistritoMunicipal dist = new DistritoMunicipal(1, 1, sub);

        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setCodigoSieInfraestructura("SIE-001");
        infra.setNombreEdificio("Colegio A");
        infra.setDistritoMunicipal(dist);
        infra.setMarcaBaja(false);

        UnidadEducativa ue1 = new UnidadEducativa();
        ue1.setCantidadEstudiantes(350);
        UnidadEducativa ue2 = new UnidadEducativa();
        ue2.setCantidadEstudiantes(500);

        when(sieInfraestructuraRepository.findByMarcaBajaFalseOrderByNombreEdificioAsc()).thenReturn(List.of(infra));
        when(unidadEducativaRepository.findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(1))
                .thenReturn(List.of(ue1, ue2));

        List<SieInfraestructuraDTO> result = sieInfraestructuraService.listarInfraestructurasActivas();

        assertEquals(1, result.size());
        assertEquals(500, result.get(0).getMatriculaMaximaTurno());
        assertEquals("Centro", result.get(0).getNombreSubalcaldia());
    }

    @Test
    void testValidarPerimetroGps_Inside() {
        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setCodigoSieInfraestructura("SIE-001");
        // Rectángulo entre lng: -68.133 a -68.131 y lat: -16.501 a -16.499
        infra.setAreaPoligonoGps("POLYGON((-68.133 -16.501, -68.131 -16.501, -68.131 -16.499, -68.133 -16.499, -68.133 -16.501))");

        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));

        ValidacionGpsRequestDTO req = ValidacionGpsRequestDTO.builder()
                .idSieInfraestructura(1)
                .latitud(-16.5000)
                .longitud(-68.1320)
                .build();

        ValidacionGpsResponseDTO res = sieInfraestructuraService.validarPerimetroGps(req);

        assertTrue(res.getDentroDelPerimetro());
        assertTrue(res.getMensaje().contains("dentro"));
    }

    @Test
    void testValidarPerimetroGps_Outside() {
        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setCodigoSieInfraestructura("SIE-001");
        infra.setAreaPoligonoGps("POLYGON((-68.133 -16.501, -68.131 -16.501, -68.131 -16.499, -68.133 -16.499, -68.133 -16.501))");

        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));

        ValidacionGpsRequestDTO req = ValidacionGpsRequestDTO.builder()
                .idSieInfraestructura(1)
                .latitud(-16.6000)
                .longitud(-68.1320)
                .build();

        ValidacionGpsResponseDTO res = sieInfraestructuraService.validarPerimetroGps(req);

        assertFalse(res.getDentroDelPerimetro());
        assertTrue(res.getMensaje().contains("fuera"));
    }
}

