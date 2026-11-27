package bo.gob.lapaz.geopatedu.infraestructura.service;

import bo.gob.lapaz.geopatedu.infraestructura.dto.DistritoMunicipalDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraCreateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.SubalcaldiaDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionGpsRequestDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionGpsResponseDTO;
import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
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

        @Mock
        private bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository activoFijoRepository;

        @Mock
        private bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository historialMovimientoRepository;

        @Mock
        private bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository usuarioRepository;

        @Mock
        private bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService bitacoraAuditoriaService;

        @Mock
        private bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository relevoCustodiaRepository;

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
                when(distritoMunicipalRepository.findBySubalcaldia_IdSubalcaldiaOrderByNumeroDistritoAsc(1))
                                .thenReturn(List.of(d));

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
                                .areaPoligonoGps(
                                                "POLYGON((-68.133 -16.501, -68.131 -16.501, -68.131 -16.499, -68.133 -16.499, -68.133 -16.501))")
                                .idDistrito(1)
                                .usuarioCreacion(1)
                                .build();

                Subalcaldia s = new Subalcaldia(1, "Centro");
                DistritoMunicipal d = new DistritoMunicipal(1, 1, s);

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario dme = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                dme.setIdUsuario(1);
                dme.setRol(3); // DME Rol 3
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(dme));

                when(sieInfraestructuraRepository.findByCodigoSieInfraestructura("SIE-001"))
                                .thenReturn(Optional.empty());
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
                                .usuarioCreacion(1)
                                .build();

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario dme = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                dme.setIdUsuario(1);
                dme.setRol(3); // DME Rol 3
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(dme));

                when(sieInfraestructuraRepository.findByCodigoSieInfraestructura("SIE-001"))
                                .thenReturn(Optional.of(new SieInfraestructura()));

                assertThrows(IllegalArgumentException.class,
                                () -> sieInfraestructuraService.registrarInfraestructura(dto));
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

                when(sieInfraestructuraRepository.findByMarcaBajaFalseOrderByNombreEdificioAsc())
                                .thenReturn(List.of(infra));
                when(unidadEducativaRepository
                                .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(1))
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
                infra.setAreaPoligonoGps(
                                "POLYGON((-68.133 -16.501, -68.131 -16.501, -68.131 -16.499, -68.133 -16.499, -68.133 -16.501))");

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
                infra.setAreaPoligonoGps(
                                "POLYGON((-68.133 -16.501, -68.131 -16.501, -68.131 -16.499, -68.133 -16.499, -68.133 -16.501))");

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

        @Test
        void testDesignarUeResponsable_Exitoso() {
                SieInfraestructura infra = new SieInfraestructura();
                infra.setIdSieInfraestructura(1);
                infra.setNombreEdificio("Predio Escolar Copacabana");

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(10);
                ue.setNombreColegio("Colegio Copacabana Turno Mañana");
                ue.setSieInfraestructura(infra);
                ue.setMarcaBaja(false);
                ue.setUsuarioDirectorTitularActual(4);

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario director = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                director.setIdUsuario(4);
                director.setNombres("Víctor Hugo");
                director.setApellidos("Morales");

                Ambiente ambCompartido = new Ambiente();
                ambCompartido.setIdAmbiente(5);
                ambCompartido.setTipoUso(2); // Compartido
                ambCompartido.setSieInfraestructura(infra);

                bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo activoCompartido = new bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo();
                activoCompartido.setIdActivo(100);
                activoCompartido.setCodigoPatrimonial("PAT-100");
                activoCompartido.setAmbiente(ambCompartido);
                activoCompartido.setUsuarioCustodio(99); // Custodio anterior

                bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO dto = bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO
                                .builder()
                                .idUeResponsable(10)
                                .usuarioUbm(1)
                                .observaciones("Designación de responsable turno mañana")
                                .build();

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario operadorUbm = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                operadorUbm.setIdUsuario(1);
                operadorUbm.setRol(1); // UBM autorizado Rol 1

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(operadorUbm));
                when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
                when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ue));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
                when(activoFijoRepository.findActivosCompartidosPorInfraestructura(1))
                                .thenReturn(List.of(activoCompartido));
                when(sieInfraestructuraRepository.save(any(SieInfraestructura.class)))
                                .thenAnswer(i -> i.getArgument(0));

                SieInfraestructuraDTO resultado = sieInfraestructuraService.designarUeResponsable(1, dto);

                assertNotNull(resultado);
                assertEquals(10, resultado.getIdUeResponsable());
                assertEquals("Colegio Copacabana Turno Mañana", resultado.getNombreUeResponsable());
                assertEquals("Víctor Hugo Morales", resultado.getNombreDirectorResponsable());

                // Verificación de transferencia de custodia al nuevo director y campos de
                // auditoría
                assertEquals(4, activoCompartido.getUsuarioCustodio());
                assertEquals(1, infra.getUsuarioModificacion());
                assertNotNull(infra.getFechaModificacion());
                verify(activoFijoRepository).save(activoCompartido);
                verify(historialMovimientoRepository)
                                .save(any(bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento.class));

                org.mockito.ArgumentCaptor<bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO> bitCaptor = org.mockito.ArgumentCaptor
                                .forClass(bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO.class);
                verify(bitacoraAuditoriaService).registrarEvento(bitCaptor.capture());
                assertEquals("sie_infraestructura", bitCaptor.getValue().getTablaAfectada());
                assertEquals("DESIGNACION_UE_RESPONSABLE", bitCaptor.getValue().getAccionRealizada());
                assertEquals(1, bitCaptor.getValue().getIdRegistroAfectado());
                assertTrue(bitCaptor.getValue().getDetalleCambio().contains("Colegio Copacabana Turno Mañana"));
        }

        @Test
        void testDesignarUeResponsable_UeNoPerteneceAEdificio_LanzaExcepcion() {
                SieInfraestructura infra1 = new SieInfraestructura();
                infra1.setIdSieInfraestructura(1);

                SieInfraestructura infra2 = new SieInfraestructura();
                infra2.setIdSieInfraestructura(2);

                UnidadEducativa ueDeOtroEdificio = new UnidadEducativa();
                ueDeOtroEdificio.setIdUe(20);
                ueDeOtroEdificio.setSieInfraestructura(infra2);
                ueDeOtroEdificio.setMarcaBaja(false);
                ueDeOtroEdificio.setUsuarioDirectorTitularActual(4);

                bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO dto = bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO
                                .builder()
                                .idUeResponsable(20)
                                .usuarioUbm(1)
                                .build();

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario operadorUbm = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                operadorUbm.setIdUsuario(1);
                operadorUbm.setRol(1);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(operadorUbm));
                when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra1));
                when(unidadEducativaRepository.findById(20)).thenReturn(Optional.of(ueDeOtroEdificio));

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> sieInfraestructuraService.designarUeResponsable(1, dto));
                assertTrue(ex.getMessage().contains("no pertenece a este edificio escolar"));
        }

        @Test
        void testDesignarUeResponsable_UeEnBaja_LanzaExcepcion() {
                SieInfraestructura infra = new SieInfraestructura();
                infra.setIdSieInfraestructura(1);

                UnidadEducativa ueInactiva = new UnidadEducativa();
                ueInactiva.setIdUe(10);
                ueInactiva.setSieInfraestructura(infra);
                ueInactiva.setMarcaBaja(true);

                bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO dto = bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO
                                .builder()
                                .idUeResponsable(10)
                                .usuarioUbm(1)
                                .build();

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario operadorUbm = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                operadorUbm.setIdUsuario(1);
                operadorUbm.setRol(1);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(operadorUbm));
                when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
                when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ueInactiva));

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> sieInfraestructuraService.designarUeResponsable(1, dto));
                assertTrue(ex.getMessage().contains("dada de baja"));
        }

        @Test
        void testDesignarUeResponsable_UeSinDirectorTitular_LanzaExcepcion() {
                SieInfraestructura infra = new SieInfraestructura();
                infra.setIdSieInfraestructura(1);

                UnidadEducativa ueSinDirector = new UnidadEducativa();
                ueSinDirector.setIdUe(10);
                ueSinDirector.setSieInfraestructura(infra);
                ueSinDirector.setMarcaBaja(false);
                ueSinDirector.setUsuarioDirectorTitularActual(null);

                bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO dto = bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO
                                .builder()
                                .idUeResponsable(10)
                                .usuarioUbm(1)
                                .build();

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario operadorUbm = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                operadorUbm.setIdUsuario(1);
                operadorUbm.setRol(1);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(operadorUbm));
                when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
                when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ueSinDirector));

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> sieInfraestructuraService.designarUeResponsable(1, dto));
                assertTrue(ex.getMessage().contains("director titular"));
        }

        @Test
        void testActualizarInfraestructura_PorDme_Success() {
                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario dme = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                dme.setIdUsuario(3);
                dme.setRol(3); // DME Rol 3

                DistritoMunicipal distrito = new DistritoMunicipal();
                distrito.setIdDistrito(2);
                distrito.setNumeroDistrito(2);

                SieInfraestructura infra = new SieInfraestructura();
                infra.setIdSieInfraestructura(1);
                infra.setCodigoSieInfraestructura("INFRA-001");
                infra.setNombreEdificio("Edificio Antiguo");
                infra.setMarcaBaja(false);

                bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraUpdateDTO dto = bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraUpdateDTO
                                .builder()
                                .nombreEdificio("Edificio Renombrado por DME")
                                .codigoSieInfraestructura("INFRA-001-MOD")
                                .idDistrito(2)
                                .areaPoligonoGps(
                                                "POLYGON((-68.1 -16.4, -68.2 -16.4, -68.2 -16.5, -68.1 -16.5, -68.1 -16.4))")
                                .usuarioModificacion(3)
                                .build();

                when(usuarioRepository.findById(3)).thenReturn(Optional.of(dme));
                when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
                when(sieInfraestructuraRepository
                                .findByCodigoSieInfraestructuraAndIdSieInfraestructuraNot(
                                                "INFRA-001-MOD", 1))
                                .thenReturn(Optional.empty());
                when(distritoMunicipalRepository.findById(2)).thenReturn(Optional.of(distrito));
                when(sieInfraestructuraRepository.save(any(SieInfraestructura.class)))
                                .thenAnswer(i -> i.getArgument(0));

                SieInfraestructuraDTO result = sieInfraestructuraService.actualizarInfraestructura(1, dto);

                assertNotNull(result);
                assertEquals("Edificio Renombrado por DME", result.getNombreEdificio());
                assertEquals("INFRA-001-MOD", result.getCodigoSieInfraestructura());
        }

        @Test
        void testActualizarInfraestructura_RolNoAutorizado_LanzaSecurityException() {
                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario director = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                director.setIdUsuario(4);
                director.setRol(4);

                bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraUpdateDTO dto = bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraUpdateDTO
                                .builder()
                                .nombreEdificio("Nombre no autorizado")
                                .usuarioModificacion(4)
                                .build();

                when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));

                assertThrows(SecurityException.class,
                                () -> sieInfraestructuraService.actualizarInfraestructura(1, dto));
        }

        @Test
        void testDesignarUeResponsable_ConRelevoAbierto_LanzaIllegalStateException() {
                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario ubm = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                ubm.setIdUsuario(1);
                ubm.setRol(1); // UBM Rol 1 autorizado

                SieInfraestructura infra = new SieInfraestructura();
                infra.setIdSieInfraestructura(1);

                UnidadEducativa ueRespAnterior = new UnidadEducativa();
                ueRespAnterior.setIdUe(5);
                infra.setUeResponsable(ueRespAnterior);

                UnidadEducativa nuevaUe = new UnidadEducativa();
                nuevaUe.setIdUe(10);
                nuevaUe.setSieInfraestructura(infra);
                nuevaUe.setMarcaBaja(false);
                nuevaUe.setUsuarioDirectorTitularActual(2);

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario dir = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                dir.setIdUsuario(2);
                dir.setMarcaBaja(false);

                bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO dto = bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO
                                .builder()
                                .idUeResponsable(10)
                                .usuarioUbm(1)
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
                when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
                when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(nuevaUe));
                when(usuarioRepository.findById(2)).thenReturn(Optional.of(dir));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(10,
                                List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM", "OBSERVADO_RECHAZADO")))
                                .thenReturn(true);

                assertThrows(IllegalStateException.class,
                                () -> sieInfraestructuraService.designarUeResponsable(1, dto));
        }

        @Test
        void testDesignarUeResponsable_RolNoAutorizado_LanzaSecurityException() {
                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario director = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                director.setIdUsuario(4);
                director.setRol(4);

                bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO dto = bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO
                                .builder()
                                .idUeResponsable(10)
                                .usuarioUbm(4)
                                .build();

                when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));

                assertThrows(SecurityException.class, () -> sieInfraestructuraService.designarUeResponsable(1, dto));
        }

        @Test
        void testRegistrarInfraestructura_PorUbm_LanzaSecurityException() {
                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario ubm = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                ubm.setIdUsuario(1);
                ubm.setRol(1); // UBM no autorizado (solo DME Rol 3)

                SieInfraestructuraCreateDTO dto = SieInfraestructuraCreateDTO.builder()
                                .codigoSieInfraestructura("SIE-999")
                                .nombreEdificio("Edificio UBM Prohibido")
                                .idDistrito(1)
                                .usuarioCreacion(1)
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));

                assertThrows(SecurityException.class, () -> sieInfraestructuraService.registrarInfraestructura(dto));
        }

        @Test
        void testDesignarUeResponsable_PorDme_LanzaSecurityException() {
                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario dme = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                dme.setIdUsuario(3);
                dme.setRol(3); // DME Rol 3 ya no puede designar U.E. Responsable (solo UBM Rol 1)

                bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO dto = bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO
                                .builder()
                                .idUeResponsable(10)
                                .usuarioUbm(3)
                                .build();

                when(usuarioRepository.findById(3)).thenReturn(Optional.of(dme));

                assertThrows(SecurityException.class, () -> sieInfraestructuraService.designarUeResponsable(1, dto));
        }

        @Test
        void testActualizarInfraestructura_PorDmeIntentandoCambiarUeResponsable_LanzaSecurityException() {
                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario dme = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                dme.setIdUsuario(3);
                dme.setRol(3); // DME Rol 3

                UnidadEducativa ueActual = new UnidadEducativa();
                ueActual.setIdUe(10);

                SieInfraestructura infra = new SieInfraestructura();
                infra.setIdSieInfraestructura(1);
                infra.setCodigoSieInfraestructura("INFRA-001");
                infra.setNombreEdificio("Edificio Central");
                infra.setUeResponsable(ueActual);
                infra.setMarcaBaja(false);

                bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraUpdateDTO dto = bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraUpdateDTO
                                .builder()
                                .nombreEdificio("Edificio Central Actualizado")
                                .idUeResponsable(20) // Intento de cambio de U.E. Responsable por DME
                                .usuarioModificacion(3)
                                .build();

                when(usuarioRepository.findById(3)).thenReturn(Optional.of(dme));
                when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));

                assertThrows(SecurityException.class,
                                () -> sieInfraestructuraService.actualizarInfraestructura(1, dto));
        }

        @Test
        void testActualizarInfraestructura_PorUbm_LanzaSecurityException() {
                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario ubm = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                ubm.setIdUsuario(1);
                ubm.setRol(1); // UBM Rol 1 no puede editar datos estructurales de infraestructura

                bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraUpdateDTO dto = bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraUpdateDTO
                                .builder()
                                .nombreEdificio("Intento UBM")
                                .usuarioModificacion(1)
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));

                assertThrows(SecurityException.class,
                                () -> sieInfraestructuraService.actualizarInfraestructura(1, dto));
        }

        @Test
        void testRegistrarYActualizarInfraestructura_PoligonoMayor255_LanzaIllegalArgumentException() {
                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario dme = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                dme.setIdUsuario(3);
                dme.setRol(3);
                dme.setMarcaBaja(false);

                String poligonoExcesivo = "POLYGON((" + "-68.123456 -16.495123, ".repeat(14)
                                + "-68.123456 -16.495123))";
                assertTrue(poligonoExcesivo.length() > 255);

                SieInfraestructuraCreateDTO createDto = SieInfraestructuraCreateDTO.builder()
                                .codigoSieInfraestructura("  80739901  ")
                                .nombreEdificio("Edificio Poligono Largo")
                                .areaPoligonoGps(poligonoExcesivo)
                                .idDistrito(1)
                                .usuarioCreacion(3)
                                .build();

                when(usuarioRepository.findById(3)).thenReturn(Optional.of(dme));
                when(sieInfraestructuraRepository.findByCodigoSieInfraestructura("80739901"))
                                .thenReturn(Optional.empty());

                IllegalArgumentException exCreate = assertThrows(IllegalArgumentException.class,
                                () -> sieInfraestructuraService.registrarInfraestructura(createDto));
                assertTrue(exCreate.getMessage().contains("255"));

                SieInfraestructura infraExistente = new SieInfraestructura();
                infraExistente.setIdSieInfraestructura(1);
                infraExistente.setCodigoSieInfraestructura("80739901");
                infraExistente.setNombreEdificio("Edificio Existente");
                infraExistente.setMarcaBaja(false);

                bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraUpdateDTO updateDto = bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraUpdateDTO
                                .builder()
                                .areaPoligonoGps(poligonoExcesivo)
                                .usuarioModificacion(3)
                                .build();

                when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infraExistente));

                IllegalArgumentException exUpdate = assertThrows(IllegalArgumentException.class,
                                () -> sieInfraestructuraService.actualizarInfraestructura(1, updateDto));
                assertTrue(exUpdate.getMessage().contains("255"));
        }

        @Test
        void testActualizarYDesignarResponsable_SeteaFechaUsuarioModificacionYBitacoraLegible() {
                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario dme = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                dme.setIdUsuario(3);
                dme.setRol(3);
                dme.setMarcaBaja(false);

                Subalcaldia sub = new Subalcaldia(1, "Centro");
                DistritoMunicipal dist = new DistritoMunicipal(2, 2, sub);

                SieInfraestructura infra = new SieInfraestructura();
                infra.setIdSieInfraestructura(1);
                infra.setCodigoSieInfraestructura("80730001");
                infra.setNombreEdificio("Edificio Original");
                infra.setDistritoMunicipal(dist);
                infra.setMarcaBaja(false);

                bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraUpdateDTO dtoEdit = bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraUpdateDTO
                                .builder()
                                .nombreEdificio("Edificio Renovado")
                                .usuarioModificacion(3)
                                .build();

                when(usuarioRepository.findById(3)).thenReturn(Optional.of(dme));
                when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
                when(sieInfraestructuraRepository.save(any(SieInfraestructura.class)))
                                .thenAnswer(i -> i.getArgument(0));

                sieInfraestructuraService.actualizarInfraestructura(1, dtoEdit);

                assertEquals(3, infra.getUsuarioModificacion());
                assertNotNull(infra.getFechaModificacion());

                org.mockito.ArgumentCaptor<bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO> captor = org.mockito.ArgumentCaptor
                                .forClass(bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO.class);
                verify(bitacoraAuditoriaService).registrarEvento(captor.capture());
                assertEquals("sie_infraestructura", captor.getValue().getTablaAfectada());
                assertEquals("EDICION_EDIFICIO", captor.getValue().getAccionRealizada());
                assertEquals(1, captor.getValue().getIdRegistroAfectado());
                assertTrue(captor.getValue().getDetalleCambio().contains("Edificio Renovado"));
        }

        @Test
        void testRegistrarInfraestructura_RechazaWktAbiertoMenosDe3VerticesLat999YDistritoNulo() {
                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario dme = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                dme.setIdUsuario(3);
                dme.setRol(3);
                dme.setMarcaBaja(false);

                when(usuarioRepository.findById(3)).thenReturn(Optional.of(dme));
                when(sieInfraestructuraRepository.findByCodigoSieInfraestructura("SIE-GEO-1"))
                                .thenReturn(Optional.empty());
                when(sieInfraestructuraRepository.findByCodigoSieInfraestructuraIgnoreCase("SIE-GEO-1"))
                                .thenReturn(Optional.empty());

                // 1) WKT no cerrado
                assertThrows(IllegalArgumentException.class, () -> sieInfraestructuraService.registrarInfraestructura(
                                SieInfraestructuraCreateDTO.builder()
                                                .codigoSieInfraestructura("SIE-GEO-1")
                                                .nombreEdificio("Edificio Test")
                                                .areaPoligonoGps("POLYGON((-68.13 -16.50, -68.12 -16.50, -68.12 -16.49, -68.14 -16.49))")
                                                .idDistrito(1)
                                                .usuarioCreacion(3)
                                                .build()));

                // 2) Menos de 3 vértices distintos
                assertThrows(IllegalArgumentException.class, () -> sieInfraestructuraService.registrarInfraestructura(
                                SieInfraestructuraCreateDTO.builder()
                                                .codigoSieInfraestructura("SIE-GEO-1")
                                                .nombreEdificio("Edificio Test")
                                                .areaPoligonoGps("POLYGON((-68.13 -16.50, -68.12 -16.50, -68.13 -16.50))")
                                                .idDistrito(1)
                                                .usuarioCreacion(3)
                                                .build()));

                // 3) Coordenadas absurdas (lat = 999 / lon = -500)
                assertThrows(IllegalArgumentException.class, () -> sieInfraestructuraService.registrarInfraestructura(
                                SieInfraestructuraCreateDTO.builder()
                                                .codigoSieInfraestructura("SIE-GEO-1")
                                                .nombreEdificio("Edificio Test")
                                                .areaPoligonoGps("POLYGON((-500 999, -68.12 -16.50, -68.12 -16.49, -500 999))")
                                                .idDistrito(1)
                                                .usuarioCreacion(3)
                                                .build()));

                // 4) idDistrito == null -> IllegalArgumentException (HTTP 400, no 500)
                IllegalArgumentException exDist = assertThrows(IllegalArgumentException.class,
                                () -> sieInfraestructuraService.registrarInfraestructura(
                                                SieInfraestructuraCreateDTO.builder()
                                                                .codigoSieInfraestructura("SIE-GEO-1")
                                                                .nombreEdificio("Edificio Test")
                                                                .areaPoligonoGps("POLYGON((-68.133 -16.501, -68.131 -16.501, -68.131 -16.499, -68.133 -16.501))")
                                                                .idDistrito(null)
                                                                .usuarioCreacion(3)
                                                                .build()));
                assertTrue(exDist.getMessage().contains("distrito"));
        }

        @Test
        void testCodigoSieDuplicadoCaseInsensitive_YDesignarResponsableConRelevoObservadoRechazado() {
                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario dme = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                dme.setIdUsuario(3);
                dme.setRol(3);
                dme.setMarcaBaja(false);

                when(usuarioRepository.findById(3)).thenReturn(Optional.of(dme));
                when(sieInfraestructuraRepository.findByCodigoSieInfraestructura("infra-8073001"))
                                .thenReturn(Optional.empty());
                when(sieInfraestructuraRepository.findByCodigoSieInfraestructuraIgnoreCase("infra-8073001"))
                                .thenReturn(Optional.of(new SieInfraestructura()));

                assertThrows(IllegalArgumentException.class, () -> sieInfraestructuraService.registrarInfraestructura(
                                SieInfraestructuraCreateDTO.builder()
                                                .codigoSieInfraestructura("  infra-8073001  ")
                                                .nombreEdificio("Duplicado Case")
                                                .areaPoligonoGps("POLYGON((-68.133 -16.501, -68.131 -16.501, -68.131 -16.499, -68.133 -16.501))")
                                                .idDistrito(1)
                                                .usuarioCreacion(3)
                                                .build()));

                // Designar responsable bloqueado por relevo en OBSERVADO_RECHAZADO
                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario ubm = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                ubm.setIdUsuario(1);
                ubm.setRol(1);
                ubm.setMarcaBaja(false);

                SieInfraestructura infra = new SieInfraestructura();
                infra.setIdSieInfraestructura(1);

                UnidadEducativa ueAnterior = new UnidadEducativa();
                ueAnterior.setIdUe(5);
                infra.setUeResponsable(ueAnterior);

                UnidadEducativa ueNueva = new UnidadEducativa();
                ueNueva.setIdUe(10);
                ueNueva.setSieInfraestructura(infra);
                ueNueva.setMarcaBaja(false);
                ueNueva.setUsuarioDirectorTitularActual(4);

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario dir = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                dir.setIdUsuario(4);
                dir.setMarcaBaja(false);

                List<String> estados = List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM", "OBSERVADO_RECHAZADO");
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
                when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
                when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ueNueva));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dir));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(10, estados))
                                .thenReturn(false);
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(5, estados))
                                .thenReturn(true);

                assertThrows(IllegalStateException.class, () -> sieInfraestructuraService.designarUeResponsable(
                                1,
                                bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO.builder()
                                                .idUeResponsable(10)
                                                .usuarioUbm(1)
                                                .build()));
        }
}
