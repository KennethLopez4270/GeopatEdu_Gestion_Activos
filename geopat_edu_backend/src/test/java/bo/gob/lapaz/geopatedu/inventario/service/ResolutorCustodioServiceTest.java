package bo.gob.lapaz.geopatedu.inventario.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResolutorCustodioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private RelevoCustodiaRepository relevoCustodiaRepository;

    @InjectMocks
    private ResolutorCustodioServiceImpl resolutorCustodioService;

    @Test
    void testResolverCustodio_AmbienteNulo_RetornaFallback() {
        Integer res = resolutorCustodioService.resolverCustodioPorAmbiente(null, 99);
        assertEquals(99, res);
    }

    @Test
    void testResolverCustodio_AmbienteExclusivo_RetornaDirectorTitularUe() {
        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(10);
        ue.setUsuarioDirectorTitularActual(4);

        Ambiente ambExclusivo = new Ambiente();
        ambExclusivo.setIdAmbiente(1);
        ambExclusivo.setTipoUso(1); // Exclusivo
        ambExclusivo.setUnidadEducativa(ue);

        when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                eq(10), eq(99), any())).thenReturn(false);

        Integer res = resolutorCustodioService.resolverCustodioPorAmbiente(ambExclusivo, 99);
        assertEquals(4, res);
    }

    @Test
    void testResolverCustodio_AmbienteCompartido_ConUeResponsable_RetornaDirectorResponsable() {
        UnidadEducativa ueResp = new UnidadEducativa();
        ueResp.setIdUe(20);
        ueResp.setUsuarioDirectorTitularActual(8);

        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setUeResponsable(ueResp);

        Ambiente ambCompartido = new Ambiente();
        ambCompartido.setIdAmbiente(2);
        ambCompartido.setTipoUso(2); // Compartido
        ambCompartido.setSieInfraestructura(infra);

        when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                eq(20), eq(99), any())).thenReturn(false);

        Integer res = resolutorCustodioService.resolverCustodioPorAmbiente(ambCompartido, 99);
        assertEquals(8, res);
    }

    @Test
    void testResolverCustodio_AmbienteCompartido_SinUeResponsable_ConservaComportamientoAnterior() {
        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setUeResponsable(null); // Sin responsable designada

        Ambiente ambCompartido = new Ambiente();
        ambCompartido.setIdAmbiente(2);
        ambCompartido.setTipoUso(2); // Compartido
        ambCompartido.setSieInfraestructura(infra);

        Integer res = resolutorCustodioService.resolverCustodioPorAmbiente(ambCompartido, 99);
        assertEquals(99, res);
    }

    @Test
    void testResolverCustodio_AmbienteCompartido_UeResponsableSinDirector_UsaFallback() {
        UnidadEducativa ueResp = new UnidadEducativa();
        ueResp.setIdUe(20);
        ueResp.setUsuarioDirectorTitularActual(null); // Sin director en columna

        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setUeResponsable(ueResp);

        Ambiente ambCompartido = new Ambiente();
        ambCompartido.setIdAmbiente(2);
        ambCompartido.setTipoUso(2);
        ambCompartido.setSieInfraestructura(infra);

        when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                eq(20), eq(99), any())).thenReturn(false);
        when(usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, 20))
                .thenReturn(List.of()); // Tampoco en tabla usuarios

        Integer res = resolutorCustodioService.resolverCustodioPorAmbiente(ambCompartido, 99);
        assertEquals(99, res);
    }

    @Test
    void testResolverCustodio_DirectorSalienteEnRelevo_ConservaCustodioSaliente() {
        UnidadEducativa ueResp = new UnidadEducativa();
        ueResp.setIdUe(20);
        ueResp.setUsuarioDirectorTitularActual(8); // Nuevo director

        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setUeResponsable(ueResp);

        Ambiente ambCompartido = new Ambiente();
        ambCompartido.setIdAmbiente(2);
        ambCompartido.setTipoUso(2);
        ambCompartido.setSieInfraestructura(infra);

        // El custodio 4 está en relevo saliente activo en la UE responsable
        when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                eq(20), eq(4), any())).thenReturn(true);

        Integer res = resolutorCustodioService.resolverCustodioPorAmbiente(ambCompartido, 4);
        assertEquals(4, res);
    }
}
