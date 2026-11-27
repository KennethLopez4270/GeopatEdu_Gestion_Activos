package bo.gob.lapaz.geopatedu.seguridad.service;

import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.BitacoraAuditoria;
import bo.gob.lapaz.geopatedu.seguridad.repository.BitacoraAuditoriaRepository;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BitacoraAuditoriaServiceTest {

    @Mock
    private BitacoraAuditoriaRepository bitacoraAuditoriaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private BitacoraAuditoriaServiceImpl bitacoraAuditoriaService;

    private BitacoraAuditoria log1;

    @BeforeEach
    void setUp() {
        log1 = new BitacoraAuditoria(1, 10, "INICIO_SESION", "192.168.1.1", "-16.50,-68.15", "uuid-123", LocalDateTime.now());
    }

    @Test
    void testRegistrarEvento() {
        BitacoraCreateDTO dto = BitacoraCreateDTO.builder()
                .idUsuario(10)
                .accionRealizada("INICIO_SESION")
                .ipOrigen("192.168.1.1")
                .coordenadasGps("-16.50,-68.15")
                .codigoUuidRespaldo("uuid-123")
                .build();

        when(bitacoraAuditoriaRepository.save(any(BitacoraAuditoria.class))).thenReturn(log1);

        BitacoraDTO result = bitacoraAuditoriaService.registrarEvento(dto);

        assertNotNull(result);
        assertEquals(1, result.getIdLog());
        assertEquals("INICIO_SESION", result.getAccionRealizada());

        ArgumentCaptor<BitacoraAuditoria> captor = ArgumentCaptor.forClass(BitacoraAuditoria.class);
        verify(bitacoraAuditoriaRepository).save(captor.capture());
        assertEquals(10, captor.getValue().getIdUsuario());
        assertNotNull(captor.getValue().getFechaHora());
    }

    @Test
    void testListarTodo() {
        when(bitacoraAuditoriaRepository.findAllByOrderByFechaHoraDesc()).thenReturn(List.of(log1));

        List<BitacoraDTO> result = bitacoraAuditoriaService.listarTodo();

        assertEquals(1, result.size());
        assertEquals("INICIO_SESION", result.get(0).getAccionRealizada());
    }

    @Test
    void testListarPorUsuario() {
        when(bitacoraAuditoriaRepository.findByIdUsuarioOrderByFechaHoraDesc(10)).thenReturn(List.of(log1));

        List<BitacoraDTO> result = bitacoraAuditoriaService.listarPorUsuario(10);

        assertEquals(1, result.size());
        assertEquals(10, result.get(0).getIdUsuario());
    }

    @Test
    void testBuscarPorUuid() {
        when(bitacoraAuditoriaRepository.findByCodigoUuidRespaldo("uuid-123")).thenReturn(Optional.of(log1));

        BitacoraDTO result = bitacoraAuditoriaService.buscarPorUuid("uuid-123");

        assertNotNull(result);
        assertEquals("uuid-123", result.getCodigoUuidRespaldo());
    }

    @Test
    void testBuscarPorUuidNotFound() {
        when(bitacoraAuditoriaRepository.findByCodigoUuidRespaldo("uuid-999")).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> bitacoraAuditoriaService.buscarPorUuid("uuid-999"));
    }

    @Test
    void testNormalizacionAccion_TrasladoPersonalApoyoNoSeClasificaComoTrasladoAula() {
        BitacoraAuditoria trasladoApoyo = new BitacoraAuditoria(
                2, 1, "TRASLADO_PERSONAL_APOYO", "INTERNAL", null, null, LocalDateTime.now());
        trasladoApoyo.setTablaAfectada("usuarios");
        trasladoApoyo.setIdRegistroAfectado(51);
        trasladoApoyo.setDetalleCambio("Traslado de personal de apoyo: Ana Rojas (CI: 5511223, Rol: Secretaría U.E.) de U.E. A a U.E. B.");

        BitacoraAuditoria bajaUsuario = new BitacoraAuditoria(
                3, 1, "BAJA_USUARIO", "INTERNAL", null, null, LocalDateTime.now());
        bajaUsuario.setTablaAfectada("usuarios");
        bajaUsuario.setIdRegistroAfectado(40);
        bajaUsuario.setDetalleCambio("Baja lógica de usuario: Carlos Mendoza (CI: 4000040, Rol: Director de U.E.).");

        BitacoraAuditoria trasladoAula = new BitacoraAuditoria(
                4, 1, "TRASLADO_ACTIVO_AULA", "INTERNAL", null, null, LocalDateTime.now());

        when(bitacoraAuditoriaRepository.findAllByOrderByFechaHoraDesc())
                .thenReturn(List.of(trasladoApoyo, bajaUsuario, trasladoAula));

        List<BitacoraDTO> resultado = bitacoraAuditoriaService.listarTodo();

        assertEquals(3, resultado.size());
        assertEquals("TRASLADO_PERSONAL_APOYO", resultado.get(0).getAccion());
        assertEquals("usuarios", resultado.get(0).getTablaAfectada());
        assertEquals(51, resultado.get(0).getIdRegistroAfectado());
        assertEquals("BAJA_USUARIO", resultado.get(1).getAccion());
        assertEquals("TRASLADO_AULA", resultado.get(2).getAccion());
    }

    @Test
    void testNormalizacionAccion_Modulos3y4NoSeReclasificanErroneamente() {
        List<String> accionesModulos3y4 = List.of(
                "CREACION_EDIFICIO",
                "EDICION_EDIFICIO",
                "DESIGNACION_UE_RESPONSABLE",
                "CREACION_UE",
                "EDICION_UE",
                "ACTUALIZACION_MATRICULA_UE",
                "DESIGNACION_DIRECTOR_TITULAR",
                "CREACION_AMBIENTE",
                "EDICION_AMBIENTE",
                "BAJA_AMBIENTE"
        );

        List<BitacoraAuditoria> registros = new java.util.ArrayList<>();
        int id = 100;
        for (String accion : accionesModulos3y4) {
            BitacoraAuditoria item = new BitacoraAuditoria(id++, 1, accion, "INTERNAL", null, null, LocalDateTime.now());
            item.setTablaAfectada(accion.contains("EDIFICIO") || accion.contains("RESPONSABLE")
                    ? "sie_infraestructura"
                    : (accion.contains("AMBIENTE") ? "ambientes" : "unidades_educativas"));
            item.setDetalleCambio("Detalle legible de " + accion);
            registros.add(item);
        }

        when(bitacoraAuditoriaRepository.findAllByOrderByFechaHoraDesc()).thenReturn(registros);

        List<BitacoraDTO> resultado = bitacoraAuditoriaService.listarTodo();
        assertEquals(accionesModulos3y4.size(), resultado.size());

        for (int i = 0; i < accionesModulos3y4.size(); i++) {
            assertEquals(accionesModulos3y4.get(i), resultado.get(i).getAccion(),
                    "La acción " + accionesModulos3y4.get(i) + " no debe reclasificarse erróneamente");
        }
    }

    @Test
    void testNormalizacionAccion_Modulos5y6NoSeReclasificanErroneamente() {
        List<String> accionesModulos5y6 = List.of(
                "DERIVAR_DOTACION_UBM",
                "HOMOLOGACION_OFICIAL_UBM_LOTE",
                "BAJA_CATALOGO",
                "CREACION_CATALOGO",
                "EDICION_CATALOGO",
                "REACTIVACION_CATALOGO",
                "CARGA_LOTE_MIGRACION",
                "VISTO_BUENO_DIRECTOR_MIGRACION",
                "OBSERVACION_DIRECTOR_MIGRACION",
                "RECHAZAR_SOLICITUD_DOTACION_DME",
                "REPORTE_ASIGNACIONES_FUNCIONARIO",
                "CREACION_INCORPORACION",
                "APROBACION_INCORPORACION",
                "RECHAZO_INCORPORACION"
        );

        List<BitacoraAuditoria> registros = new java.util.ArrayList<>();
        int id = 200;
        for (String accion : accionesModulos5y6) {
            BitacoraAuditoria item = new BitacoraAuditoria(id++, 1, accion, "INTERNAL", null, null, LocalDateTime.now());
            item.setTablaAfectada("catalogo_bienes");
            item.setDetalleCambio("Detalle legible de " + accion);
            registros.add(item);
        }

        when(bitacoraAuditoriaRepository.findAllByOrderByFechaHoraDesc()).thenReturn(registros);

        List<BitacoraDTO> resultado = bitacoraAuditoriaService.listarTodo();
        assertEquals(accionesModulos5y6.size(), resultado.size());

        for (int i = 0; i < accionesModulos5y6.size(); i++) {
            assertEquals(accionesModulos5y6.get(i), resultado.get(i).getAccion(),
                    "La acción " + accionesModulos5y6.get(i) + " no debe reclasificarse como RESOLUCION_UBM o SOLICITUD_BAJA");
        }
    }

    @Test
    void testNormalizacionAccion_Modulos9y10NoSeReclasificanErroneamente() {
        List<String> accionesModulos9y10 = List.of(
                "TRASLADO_INTERNO_EJECUTADO",
                "SOLICITUD_TRASLADO_INTERNO",
                "APROBACION_TRASLADO_INTERNO",
                "RECHAZO_TRASLADO_INTERNO",
                "CREACION_TRANSFERENCIA_UE",
                "CARGA_ACTA_TRANSFERENCIA_UE"
        );

        List<BitacoraAuditoria> registros = new java.util.ArrayList<>();
        int id = 300;
        for (String accion : accionesModulos9y10) {
            BitacoraAuditoria item = new BitacoraAuditoria(id++, 1, accion, "INTERNAL", null, null, LocalDateTime.now());
            item.setTablaAfectada(accion.contains("TRANSFERENCIA") ? "transferencias_custodia" : "historial_movimientos");
            item.setDetalleCambio("Detalle legible de " + accion);
            registros.add(item);
        }

        when(bitacoraAuditoriaRepository.findAllByOrderByFechaHoraDesc()).thenReturn(registros);

        List<BitacoraDTO> resultado = bitacoraAuditoriaService.listarTodo();
        assertEquals(accionesModulos9y10.size(), resultado.size());

        for (int i = 0; i < accionesModulos9y10.size(); i++) {
            assertEquals(accionesModulos9y10.get(i), resultado.get(i).getAccion(),
                    "La acción " + accionesModulos9y10.get(i) + " no debe reclasificarse como TRASLADO_AULA ni RESOLUCION_UBM");
        }
    }

    @Test
    void testNormalizacionAccion_Modulo11BajasYAdjuntosNoSeReclasificanErroneamente() {
        List<String> accionesModulo11 = List.of(
                "REPORTE_DANO_ACTIVO",
                "VOBO_DIRECTOR_BAJA",
                "REPARACION_INTERNA_ACTIVO",
                "APROBACION_BAJA_UBM",
                "OBSERVACION_BAJA_UBM",
                "RECHAZO_BAJA_UBM",
                "CARGA_ADJUNTO_TRAMITE",
                "ELIMINACION_ADJUNTO_TRAMITE"
        );

        List<BitacoraAuditoria> registros = new java.util.ArrayList<>();
        int id = 400;
        for (String accion : accionesModulo11) {
            BitacoraAuditoria item = new BitacoraAuditoria(id++, 1, accion, "INTERNAL", null, null, LocalDateTime.now());
            item.setTablaAfectada(accion.contains("ADJUNTO") ? "documentos_adjuntos_tramite" : "historial_movimientos");
            item.setDetalleCambio("Detalle legible de " + accion);
            registros.add(item);
        }

        when(bitacoraAuditoriaRepository.findAllByOrderByFechaHoraDesc()).thenReturn(registros);

        List<BitacoraDTO> resultado = bitacoraAuditoriaService.listarTodo();
        assertEquals(accionesModulo11.size(), resultado.size());

        for (int i = 0; i < accionesModulo11.size(); i++) {
            assertEquals(accionesModulo11.get(i), resultado.get(i).getAccion(),
                    "La acción " + accionesModulo11.get(i) + " debe preservarse exactamente sin reclasificarse a SOLICITUD_BAJA");
        }
    }

    @Test
    void testNormalizacionAccion_Modulo12RelevoYReasignacionNoSeColapsan() {
        List<String> accionesModulo12 = List.of(
                "INICIO_RELEVO_CUSTODIA",
                "CARGA_ACTA_RELEVO",
                "APROBACION_RELEVO_UBM",
                "OBSERVACION_RELEVO_UBM",
                "REASIGNACION_MASIVA_DIRECTORES"
        );

        List<BitacoraAuditoria> registros = new java.util.ArrayList<>();
        int id = 500;
        for (String accion : accionesModulo12) {
            BitacoraAuditoria item = new BitacoraAuditoria(id++, 1, accion, "INTERNAL", null, null, LocalDateTime.now());
            item.setTablaAfectada(accion.contains("REASIGNACION") ? "historial_asignacion_directores" : "relevos_custodia");
            item.setDetalleCambio("Detalle legible de " + accion);
            registros.add(item);
        }

        when(bitacoraAuditoriaRepository.findAllByOrderByFechaHoraDesc()).thenReturn(registros);

        List<BitacoraDTO> resultado = bitacoraAuditoriaService.listarTodo();
        assertEquals(accionesModulo12.size(), resultado.size());

        for (int i = 0; i < accionesModulo12.size(); i++) {
            assertEquals(accionesModulo12.get(i), resultado.get(i).getAccion(),
                    "La acción " + accionesModulo12.get(i) + " debe preservarse sin colapsarse en RELEVO_CUSTODIA");
        }
    }

    @Test
    void testNormalizacionAccion_Modulos13y14NoSeColapsan() {
        List<String> accionesModulos13y14 = List.of(
                "INSPECCION_PERIMETRAL_AMBIENTE",
                "GENERACION_CIERRE_GESTION",
                "CARGA_PDF_CIERRE_GESTION",
                "APROBACION_CIERRE_UBM",
                "OBSERVACION_CIERRE_UBM"
        );

        List<BitacoraAuditoria> registros = new java.util.ArrayList<>();
        int id = 600;
        for (String accion : accionesModulos13y14) {
            BitacoraAuditoria item = new BitacoraAuditoria(id++, 1, accion, "INTERNAL", null, null, LocalDateTime.now());
            item.setTablaAfectada(accion.startsWith("INSPECCION") ? "verificaciones_perimetrales" : "declaraciones_juradas");
            item.setDetalleCambio("Detalle legible de " + accion);
            registros.add(item);
        }

        when(bitacoraAuditoriaRepository.findAllByOrderByFechaHoraDesc()).thenReturn(registros);

        List<BitacoraDTO> resultado = bitacoraAuditoriaService.listarTodo();
        assertEquals(accionesModulos13y14.size(), resultado.size());

        for (int i = 0; i < accionesModulos13y14.size(); i++) {
            assertEquals(accionesModulos13y14.get(i), resultado.get(i).getAccion(),
                    "La acción " + accionesModulos13y14.get(i) + " debe preservarse sin colapsarse en CIERRE_GESTION");
        }
    }

    @Test
    void testNormalizacionAccion_Modulo1IntentoLoginFallidoYUsuarioNulo() {
        BitacoraAuditoria fallido = new BitacoraAuditoria(
                701, null, "INTENTO_LOGIN_FALLIDO", "190.181.10.20", null, null, LocalDateTime.now());
        fallido.setTablaAfectada("usuarios");
        fallido.setDetalleCambio("Intento de inicio de sesión fallido para CI: 9999999 desde IP 190.181.10.20.");

        when(bitacoraAuditoriaRepository.findAllByOrderByFechaHoraDesc()).thenReturn(List.of(fallido));

        List<BitacoraDTO> resultado = bitacoraAuditoriaService.listarTodo();

        assertEquals(1, resultado.size());
        assertEquals("INTENTO_LOGIN_FALLIDO", resultado.get(0).getAccion());
        assertEquals("usuarios", resultado.get(0).getTablaAfectada());
        assertEquals("Acceso No Identificado", resultado.get(0).getNombreUsuario());
    }

    @Test
    void testNormalizacionAccion_Puntos14y164PreservanAccionesSinColapsar() {
        BitacoraAuditoria cambioClave = new BitacoraAuditoria(
                801, 5, "CAMBIO_CONTRASENA_PROPIA", "127.0.0.1", null, null, LocalDateTime.now());
        cambioClave.setTablaAfectada("usuarios");
        cambioClave.setDetalleCambio("Cambio de contraseña propia.");

        BitacoraAuditoria cierreAsistido = new BitacoraAuditoria(
                802, 1, "GENERACION_CIERRE_GESTION_ASISTIDA_UBM", "127.0.0.1", null, "uuid-asist", LocalDateTime.now());
        cierreAsistido.setTablaAfectada("declaraciones_juradas");
        cierreAsistido.setDetalleCambio("Emisión asistida por UBM.");

        when(bitacoraAuditoriaRepository.findAllByOrderByFechaHoraDesc())
                .thenReturn(List.of(cambioClave, cierreAsistido));

        List<BitacoraDTO> resultado = bitacoraAuditoriaService.listarTodo();

        assertEquals(2, resultado.size());
        assertEquals("CAMBIO_CONTRASENA_PROPIA", resultado.get(0).getAccion());
        assertEquals("GENERACION_CIERRE_GESTION_ASISTIDA_UBM", resultado.get(1).getAccion());
    }

    @Test
    void testRegistrarEvento_ReintentaAnteColisionUuidYGarantizaUnicidad() {
        BitacoraCreateDTO dto = BitacoraCreateDTO.builder()
                .idUsuario(1)
                .accionRealizada("CREACION_ACTIVO")
                .ipOrigen("127.0.0.1")
                .codigoUuidRespaldo(null)
                .build();

        when(bitacoraAuditoriaRepository.existsByCodigoUuidRespaldo(org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(true, true, false);
        when(bitacoraAuditoriaRepository.save(any(BitacoraAuditoria.class))).thenAnswer(inv -> {
            BitacoraAuditoria saved = inv.getArgument(0);
            saved.setIdLog(901);
            return saved;
        });

        BitacoraDTO res = bitacoraAuditoriaService.registrarEvento(dto);

        assertNotNull(res.getCodigoUuidRespaldo());
        assertEquals(36, res.getCodigoUuidRespaldo().length());
        verify(bitacoraAuditoriaRepository, org.mockito.Mockito.times(3))
                .existsByCodigoUuidRespaldo(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void testRegistrarEvento_UuidExternoDuplicado_RegeneraUuidUnico() {
        BitacoraCreateDTO dto = BitacoraCreateDTO.builder()
                .idUsuario(1)
                .accionRealizada("CREACION_ACTIVO")
                .codigoUuidRespaldo("uuid-ya-existente")
                .build();

        when(bitacoraAuditoriaRepository.existsByCodigoUuidRespaldo("uuid-ya-existente")).thenReturn(true);
        when(bitacoraAuditoriaRepository.existsByCodigoUuidRespaldo(
                org.mockito.ArgumentMatchers.argThat(u -> u != null && !"uuid-ya-existente".equals(u))))
                .thenReturn(false);
        when(bitacoraAuditoriaRepository.save(any(BitacoraAuditoria.class))).thenAnswer(inv -> {
            BitacoraAuditoria saved = inv.getArgument(0);
            saved.setIdLog(902);
            return saved;
        });

        BitacoraDTO res = bitacoraAuditoriaService.registrarEvento(dto);

        assertNotNull(res.getCodigoUuidRespaldo());
        org.junit.jupiter.api.Assertions.assertNotEquals("uuid-ya-existente", res.getCodigoUuidRespaldo());
    }

    @Test
    void testListarTodo_FiltraPorRangoFechasInclusivo() {
        java.time.LocalDate desde = java.time.LocalDate.of(2026, 11, 1);
        java.time.LocalDate hasta = java.time.LocalDate.of(2026, 11, 30);

        when(bitacoraAuditoriaRepository.findByFechaHoraBetweenOrderByFechaHoraDesc(
                desde.atStartOfDay(), hasta.atTime(java.time.LocalTime.MAX)))
                .thenReturn(List.of(log1));
        when(bitacoraAuditoriaRepository.findByFechaHoraGreaterThanEqualOrderByFechaHoraDesc(
                desde.atStartOfDay()))
                .thenReturn(List.of(log1));
        when(bitacoraAuditoriaRepository.findByFechaHoraLessThanEqualOrderByFechaHoraDesc(
                hasta.atTime(java.time.LocalTime.MAX)))
                .thenReturn(List.of(log1));

        assertEquals(1, bitacoraAuditoriaService.listarTodo(desde, hasta).size());
        assertEquals(1, bitacoraAuditoriaService.listarTodo(desde, null).size());
        assertEquals(1, bitacoraAuditoriaService.listarTodo(null, hasta).size());
    }

    @Test
    void testListarTodo_FechaDesdePosteriorAFechaHasta_LanzaIllegalArgumentException() {
        java.time.LocalDate desde = java.time.LocalDate.of(2026, 12, 10);
        java.time.LocalDate hasta = java.time.LocalDate.of(2026, 11, 10);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> bitacoraAuditoriaService.listarTodo(desde, hasta));
        org.junit.jupiter.api.Assertions.assertTrue(
                ex.getMessage().contains("La fecha inicial no puede ser posterior a la fecha final"));
    }
}

