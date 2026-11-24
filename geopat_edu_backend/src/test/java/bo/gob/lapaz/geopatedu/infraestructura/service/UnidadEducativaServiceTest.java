package bo.gob.lapaz.geopatedu.infraestructura.service;

import bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaCreateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaDTO;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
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

    @Mock
    private bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository activoFijoRepository;

    @Mock
    private bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository historialMovimientoRepository;

    @Mock
    private bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository relevoCustodiaRepository;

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

        Usuario dme = new Usuario();
        dme.setIdUsuario(1);
        dme.setRol(3); // DME Rol 3
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(dme));

        when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730001"))
                .thenReturn(Optional.empty());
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
                .usuarioCreacion(1)
                .build();

        Usuario dme = new Usuario();
        dme.setIdUsuario(1);
        dme.setRol(3); // DME Rol 3
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(dme));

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

        Usuario dme = new Usuario();
        dme.setIdUsuario(2);
        dme.setRol(3); // DME Rol 3
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(dme));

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

    @Test
    void testRegistrarUnidadEducativa_TurnoManana_DesplazaNoManana_SinRelevo() {
        UnidadEducativa ueRespActual = new UnidadEducativa();
        ueRespActual.setIdUe(10);
        ueRespActual.setTurno(2); // Tarde (no manana)

        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setCodigoSieInfraestructura("INFRA-001");
        infra.setUeResponsable(ueRespActual);

        Usuario dme = new Usuario();
        dme.setIdUsuario(1);
        dme.setRol(3); // DME Rol 3
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(dme));

        UnidadEducativaCreateDTO dto = UnidadEducativaCreateDTO.builder()
                .idSieInfraestructura(1)
                .nombreColegio("Colegio Manana")
                .codigoSieAcademico("80730099")
                .turno(1) // Manana
                .nivelEducativo(201)
                .cantidadEstudiantes(350)
                .usuarioCreacion(1)
                .build();

        when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730099"))
                .thenReturn(Optional.empty());
        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
        when(unidadEducativaRepository.save(any(UnidadEducativa.class))).thenAnswer(invocation -> {
            UnidadEducativa u = invocation.getArgument(0);
            u.setIdUe(20);
            return u;
        });
        when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(10,
                List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM")))
                .thenReturn(false);

        UnidadEducativaDTO result = unidadEducativaService.registrarUnidadEducativa(dto);

        assertNotNull(result);
        assertEquals(20, result.getIdUe());
        assertEquals(20, infra.getUeResponsable().getIdUe());
        verify(sieInfraestructuraRepository).save(infra);
    }

    @Test
    void testRegistrarUnidadEducativa_TurnoManana_NoDesplazaSiTieneRelevoAbierto() {
        UnidadEducativa ueRespActual = new UnidadEducativa();
        ueRespActual.setIdUe(10);
        ueRespActual.setTurno(2); // Tarde

        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setCodigoSieInfraestructura("INFRA-001");
        infra.setUeResponsable(ueRespActual);

        Usuario dme = new Usuario();
        dme.setIdUsuario(1);
        dme.setRol(3); // DME Rol 3
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(dme));

        UnidadEducativaCreateDTO dto = UnidadEducativaCreateDTO.builder()
                .idSieInfraestructura(1)
                .nombreColegio("Colegio Manana")
                .codigoSieAcademico("80730099")
                .turno(1) // Manana
                .nivelEducativo(201)
                .cantidadEstudiantes(350)
                .usuarioCreacion(1)
                .build();

        when(unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse("80730099"))
                .thenReturn(Optional.empty());
        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
        when(unidadEducativaRepository.save(any(UnidadEducativa.class))).thenAnswer(invocation -> {
            UnidadEducativa u = invocation.getArgument(0);
            u.setIdUe(20);
            return u;
        });
        when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(10,
                List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM")))
                .thenReturn(true);

        UnidadEducativaDTO result = unidadEducativaService.registrarUnidadEducativa(dto);

        assertNotNull(result);
        assertEquals(10, infra.getUeResponsable().getIdUe()); // Conserva la actual
    }

    @Test
    void testActualizarUnidadEducativa_PorDme_Success() {
        bo.gob.lapaz.geopatedu.seguridad.entity.Usuario dme = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
        dme.setIdUsuario(3);
        dme.setRol(3); // DME Rol 3

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(5);
        ue.setNombreColegio("Colegio Original");
        ue.setCodigoSieAcademico("80730005");
        ue.setTurno(2);
        ue.setCantidadEstudiantes(200);
        ue.setMarcaBaja(false);

        bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaUpdateDTO updateDTO = bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaUpdateDTO
                .builder()
                .nombreColegio("Colegio Modificado por DME")
                .codigoSieAcademico("80730005-MOD")
                .turno(1)
                .cantidadEstudiantes(320)
                .usuarioModificacion(3)
                .build();

        when(usuarioRepository.findById(3)).thenReturn(Optional.of(dme));
        when(unidadEducativaRepository.findById(5)).thenReturn(Optional.of(ue));
        when(unidadEducativaRepository.findByCodigoSieAcademicoAndIdUeNotAndMarcaBajaFalse("80730005-MOD", 5))
                .thenReturn(Optional.empty());
        when(unidadEducativaRepository.save(any(UnidadEducativa.class))).thenAnswer(i -> i.getArgument(0));

        UnidadEducativaDTO result = unidadEducativaService.actualizarUnidadEducativa(5, updateDTO);

        assertNotNull(result);
        assertEquals("Colegio Modificado por DME", result.getNombreColegio());
        assertEquals("80730005-MOD", result.getCodigoSieAcademico());
        assertEquals(320, result.getCantidadEstudiantes());
        assertEquals(1, result.getTurno());
    }

    @Test
    void testActualizarUnidadEducativa_RolNoAutorizado_LanzaSecurityException() {
        bo.gob.lapaz.geopatedu.seguridad.entity.Usuario director = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
        director.setIdUsuario(4);
        director.setRol(4); // Rol 4 (Director) no autorizado para editar catalogo educativo

        bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaUpdateDTO updateDTO = bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaUpdateDTO
                .builder()
                .nombreColegio("Intento no autorizado")
                .usuarioModificacion(4)
                .build();

        when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));

        assertThrows(SecurityException.class, () -> unidadEducativaService.actualizarUnidadEducativa(5, updateDTO));
    }

    @Test
    void testActualizarUnidadEducativa_SieDuplicado_LanzaException() {
        bo.gob.lapaz.geopatedu.seguridad.entity.Usuario ubm = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
        ubm.setIdUsuario(1);
        ubm.setRol(3); // DME Rol 3 autorizado

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(5);
        ue.setCodigoSieAcademico("80730005");
        ue.setMarcaBaja(false);

        bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaUpdateDTO updateDTO = bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaUpdateDTO
                .builder()
                .codigoSieAcademico("80739999")
                .usuarioModificacion(1)
                .build();

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
        when(unidadEducativaRepository.findById(5)).thenReturn(Optional.of(ue));
        when(unidadEducativaRepository.findByCodigoSieAcademicoAndIdUeNotAndMarcaBajaFalse("80739999", 5))
                .thenReturn(Optional.of(new UnidadEducativa()));

        assertThrows(IllegalArgumentException.class,
                () -> unidadEducativaService.actualizarUnidadEducativa(5, updateDTO));
    }

    @Test
    void testActualizarUnidadEducativa_CambioDirectorTitular_GeneraRelevoSiTieneActivos() {
        bo.gob.lapaz.geopatedu.seguridad.entity.Usuario dme = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
        dme.setIdUsuario(3);
        dme.setRol(3); // DME autorizado

        bo.gob.lapaz.geopatedu.seguridad.entity.Usuario dirNuevo = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
        dirNuevo.setIdUsuario(7);
        dirNuevo.setRol(4); // Rol 4 (Director)
        dirNuevo.setNombres("Carlos");
        dirNuevo.setApellidos("Condori");

        bo.gob.lapaz.geopatedu.seguridad.entity.Usuario dirViejo = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
        dirViejo.setIdUsuario(4);
        dirViejo.setRol(4);

        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(5);
        ue.setNombreColegio("Colegio Franz Tamayo");
        ue.setCodigoSieAcademico("80730005");
        ue.setSieInfraestructura(infra);
        ue.setUsuarioDirectorTitularActual(4); // Director actual es 4
        ue.setMarcaBaja(false);

        bo.gob.lapaz.geopatedu.seguridad.entity.Usuario ubm = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
        ubm.setIdUsuario(1);
        ubm.setRol(1);

        bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarDirectorTitularDTO designarDTO =
                bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarDirectorTitularDTO.builder()
                        .idDirectorTitular(7)
                        .usuarioUbm(1)
                        .observaciones("Designación manual por UBM")
                        .build();

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
        when(unidadEducativaRepository.findById(5)).thenReturn(Optional.of(ue));
        when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirNuevo));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirViejo));
        when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(7))
                .thenReturn(Optional.empty());
        when(activoFijoRepository.contarActivosCustodioEnUe(4, 5)).thenReturn(6L);
        bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia relGuardado = bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia
                .builder()
                .idRelevo(101)
                .estadoRelevo("PENDIENTE_FIRMA")
                .build();
        when(relevoCustodiaRepository.save(any(bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia.class)))
                .thenReturn(relGuardado);
        when(unidadEducativaRepository.save(any(UnidadEducativa.class))).thenAnswer(i -> i.getArgument(0));

        UnidadEducativaDTO result = unidadEducativaService.designarDirectorTitular(5, designarDTO);

        assertNotNull(result);
        assertEquals(7, ue.getUsuarioDirectorTitularActual());
        assertEquals(7, result.getUsuarioDirectorTitularActual());
        verify(relevoCustodiaRepository).save(any(bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia.class));
    }

    @Test
    void testRegistrarUnidadEducativa_PorUbm_LanzaSecurityException() {
        Usuario operadorUbm = new Usuario();
        operadorUbm.setIdUsuario(1);
        operadorUbm.setRol(1); // UBM no autorizado (solo DME Rol 3)

        UnidadEducativaCreateDTO dto = UnidadEducativaCreateDTO.builder()
                .idSieInfraestructura(1)
                .nombreColegio("Colegio UBM Prohibido")
                .codigoSieAcademico("80730999")
                .usuarioCreacion(1)
                .build();

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(operadorUbm));

        assertThrows(SecurityException.class, () -> unidadEducativaService.registrarUnidadEducativa(dto));
    }

    @Test
    void testActualizarUnidadEducativa_PorUbm_LanzaSecurityException() {
        Usuario operadorUbm = new Usuario();
        operadorUbm.setIdUsuario(1);
        operadorUbm.setRol(1); // UBM no autorizado (solo DME Rol 3)

        bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaUpdateDTO dto = bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaUpdateDTO
                .builder()
                .nombreColegio("Colegio Modificado UBM")
                .usuarioModificacion(1)
                .build();

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(operadorUbm));

        assertThrows(SecurityException.class, () -> unidadEducativaService.actualizarUnidadEducativa(5, dto));
    }

    @Test
    void testDesignarDirectorTitular_PorDme_LanzaSecurityException() {
        Usuario dme = new Usuario();
        dme.setIdUsuario(3);
        dme.setRol(3); // DME Rol 3 ya no puede designar Director Titular (solo UBM Rol 1)

        bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarDirectorTitularDTO dto =
                bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarDirectorTitularDTO.builder()
                        .idDirectorTitular(7)
                        .usuarioUbm(3)
                        .build();

        when(usuarioRepository.findById(3)).thenReturn(Optional.of(dme));

        assertThrows(SecurityException.class, () -> unidadEducativaService.designarDirectorTitular(5, dto));
    }

    @Test
    void testActualizarUnidadEducativa_PorDmeIntentandoCambiarDirector_LanzaSecurityException() {
        Usuario dme = new Usuario();
        dme.setIdUsuario(3);
        dme.setRol(3); // DME Rol 3

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(5);
        ue.setNombreColegio("Colegio Franz Tamayo");
        ue.setCodigoSieAcademico("80730005");
        ue.setUsuarioDirectorTitularActual(4);
        ue.setMarcaBaja(false);

        bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaUpdateDTO dto =
                bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaUpdateDTO.builder()
                        .nombreColegio("Colegio Franz Tamayo")
                        .usuarioDirectorTitularActual(7) // Intento de cambio de director por DME
                        .usuarioModificacion(3)
                        .build();

        when(usuarioRepository.findById(3)).thenReturn(Optional.of(dme));
        when(unidadEducativaRepository.findById(5)).thenReturn(Optional.of(ue));

        assertThrows(SecurityException.class, () -> unidadEducativaService.actualizarUnidadEducativa(5, dto));
    }
}
