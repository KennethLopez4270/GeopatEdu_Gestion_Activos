package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.DistritoMunicipal;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.Subalcaldia;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.CumplimientoDeclaracionUeDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResumenCumplimientoGestionDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DeclaracionJurada;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DeclaracionJuradaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DetalleDeclaracionActivoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.TransferenciaCustodiaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
@DisplayName("Control de Cumplimiento de Declaraciones Juradas por U.E. y Recordatorios UBM")
class DeclaracionJuradaCumplimientoTest {

    @Mock
    private DeclaracionJuradaRepository declaracionJuradaRepository;
    @Mock
    private DetalleDeclaracionActivoRepository detalleDeclaracionActivoRepository;
    @Mock
    private SieInfraestructuraRepository sieInfraestructuraRepository;
    @Mock
    private UnidadEducativaRepository unidadEducativaRepository;
    @Mock
    private ActivoFijoRepository activoFijoRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private NotificacionService notificacionService;
    @Mock
    private BitacoraAuditoriaService bitacoraAuditoriaService;
    @Mock
    private GeneradorPdfService generadorPdfService;
    @Mock
    private RelevoCustodiaRepository relevoCustodiaRepository;
    @Mock
    private HistorialMovimientoRepository historialMovimientoRepository;
    @Mock
    private TransferenciaCustodiaRepository transferenciaCustodiaRepository;

    @InjectMocks
    private DeclaracionJuradaServiceImpl service;

    private Usuario adminUbm;
    private Usuario tecnicoDme;
    private Usuario directorUe;
    private SieInfraestructura infraCentro;

    @BeforeEach
    void setUp() {
        adminUbm = new Usuario();
        adminUbm.setIdUsuario(1);
        adminUbm.setRol(1);
        adminUbm.setNombres("Carlos");
        adminUbm.setApellidos("Mendoza");
        adminUbm.setMarcaBaja(false);

        tecnicoDme = new Usuario();
        tecnicoDme.setIdUsuario(3);
        tecnicoDme.setRol(3);
        tecnicoDme.setNombres("Lucia");
        tecnicoDme.setApellidos("Vargas");
        tecnicoDme.setMarcaBaja(false);

        directorUe = new Usuario();
        directorUe.setIdUsuario(40);
        directorUe.setRol(4);
        directorUe.setNombres("Elena");
        directorUe.setApellidos("Paredes");
        directorUe.setCarnetIdentidad("4829103 LP");
        directorUe.setMarcaBaja(false);

        Subalcaldia sub = new Subalcaldia();
        sub.setNombreSubalcaldia("Centro");
        DistritoMunicipal distrito = new DistritoMunicipal();
        distrito.setNumeroDistrito(1);
        distrito.setSubalcaldia(sub);
        infraCentro = new SieInfraestructura();
        infraCentro.setIdSieInfraestructura(1);
        infraCentro.setNombreEdificio("Edificio Central");
        infraCentro.setDistritoMunicipal(distrito);
    }

    private UnidadEducativa crearUe(Integer id, String sie, String nombre, Integer turno, Integer idDirector, boolean baja) {
        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(id);
        ue.setCodigoSieAcademico(sie);
        ue.setNombreColegio(nombre);
        ue.setTurno(turno);
        ue.setUsuarioDirectorTitularActual(idDirector);
        ue.setSieInfraestructura(infraCentro);
        ue.setMarcaBaja(baja);
        return ue;
    }

    private Usuario crearDirector(Integer id, String nombres, String apellidos, UnidadEducativa ue) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setRol(4);
        u.setNombres(nombres);
        u.setApellidos(apellidos);
        u.setCarnetIdentidad("CI-" + id);
        u.setUnidadEducativa(ue);
        u.setMarcaBaja(false);
        return u;
    }

    private DeclaracionJurada crearDeclaracion(Integer id, UnidadEducativa ue, int gestion, int estado, boolean sellado) {
        DeclaracionJurada d = new DeclaracionJurada();
        d.setIdDeclaracion(id);
        d.setUnidadEducativa(ue);
        d.setSieInfraestructura(infraCentro);
        d.setGestion(gestion);
        d.setEstadoDeclaracion(estado);
        d.setEstaSellado(sellado);
        d.setTipoAlcance(3);
        d.setTotalActivosValidados(25);
        d.setFechaFirmaDigital(LocalDateTime.of(gestion, 11, 15, 10, 0));
        if (sellado) {
            d.setFechaSellado(LocalDateTime.of(gestion, 11, 20, 14, 30));
        }
        return d;
    }

    @Test
    @DisplayName("Cruza todas las U.E. activas en una gestión, excluye dadas de baja, calcula KPIs y ordena por prioridad")
    void obtenerCumplimientoPorGestion_cruzaEstadosCalculaKpisYOrdenaPorPrioridad() {
        UnidadEducativa ueSellada = crearUe(10, "80730010", "U.E. Ayacucho", 1, 101, false);
        UnidadEducativa ueEnviada = crearUe(11, "80730011", "U.E. Bolivar", 1, 102, false);
        UnidadEducativa ueObservada = crearUe(12, "80730012", "U.E. Copacabana", 2, 103, false);
        UnidadEducativa ueBorrador = crearUe(13, "80730013", "U.E. Don Bosco", 2, 104, false);
        UnidadEducativa ueNoPresento = crearUe(14, "80730014", "U.E. Eduardo Avaroa", 3, null, false);
        UnidadEducativa ueInactiva = crearUe(15, "80730015", "U.E. Cerrada", 1, null, true);

        Usuario dir1 = crearDirector(101, "Ana", "Gomez", ueSellada);
        Usuario dir2 = crearDirector(102, "Luis", "Mamani", ueEnviada);
        Usuario dir3 = crearDirector(103, "Rosa", "Quispe", ueObservada);
        Usuario dir4 = crearDirector(104, "Mario", "Flores", ueBorrador);

        DeclaracionJurada dSellada = crearDeclaracion(100, ueSellada, 2026, 4, true);
        DeclaracionJurada dEnviada = crearDeclaracion(101, ueEnviada, 2026, 3, false);
        DeclaracionJurada dObservada = crearDeclaracion(102, ueObservada, 2026, 5, false);
        DeclaracionJurada dBorrador = crearDeclaracion(103, ueBorrador, 2026, 1, false);

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
        when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc())
                .thenReturn(List.of(ueSellada, ueEnviada, ueObservada, ueBorrador, ueNoPresento, ueInactiva));
        when(declaracionJuradaRepository.findByGestionOrderByFechaFirmaDigitalDesc(2026))
                .thenReturn(List.of(dSellada, dEnviada, dObservada, dBorrador));
        when(usuarioRepository.findByRolAndMarcaBajaFalseOrderByApellidosAsc(4))
                .thenReturn(List.of(dir1, dir2, dir3, dir4));

        ResumenCumplimientoGestionDTO resumen = service.obtenerCumplimientoPorGestion(2026, 1);

        assertEquals(2026, resumen.getGestion());
        assertEquals(5, resumen.getTotalUnidadesEducativas());
        assertEquals(1, resumen.getTotalSelladasUbm());
        assertEquals(1, resumen.getTotalPendienteContrafirma());
        assertEquals(1, resumen.getTotalObservadas());
        assertEquals(1, resumen.getTotalPendienteFirmaDirector());
        assertEquals(1, resumen.getTotalNoPresentaron());
        assertEquals(20.0, resumen.getPorcentajeCumplimiento());

        List<CumplimientoDeclaracionUeDTO> unidades = resumen.getUnidades();
        assertEquals(5, unidades.size());

        // Verificar orden de prioridad: ENVIADA_PENDIENTE_UBM -> NO_PRESENTO -> OBSERVADA_UBM -> PENDIENTE_FIRMA_DIRECTOR -> SELLADA_UBM
        assertEquals("ENVIADA_PENDIENTE_UBM", unidades.get(0).getEstadoCumplimiento());
        assertTrue(unidades.get(0).isPresentoDeclaracion());
        assertEquals("Luis Mamani", unidades.get(0).getNombreDirectorTitular());

        assertEquals("NO_PRESENTO", unidades.get(1).getEstadoCumplimiento());
        assertFalse(unidades.get(1).isPresentoDeclaracion());
        assertEquals("Sin director titular asignado", unidades.get(1).getNombreDirectorTitular());
        assertNull(unidades.get(1).getIdDeclaracion());

        assertEquals("OBSERVADA_UBM", unidades.get(2).getEstadoCumplimiento());
        assertFalse(unidades.get(2).isPresentoDeclaracion());

        assertEquals("PENDIENTE_FIRMA_DIRECTOR", unidades.get(3).getEstadoCumplimiento());
        assertFalse(unidades.get(3).isPresentoDeclaracion());

        assertEquals("SELLADA_UBM", unidades.get(4).getEstadoCumplimiento());
        assertTrue(unidades.get(4).isPresentoDeclaracion());
        assertNotNull(unidades.get(4).getFechaSellado());
    }

    @Test
    @DisplayName("RBAC: DME (Rol 3) puede consultar el cumplimiento en modo lectura; Director (Rol 4) recibe HTTP 403")
    void obtenerCumplimientoPorGestion_rbacDmePermitidoYDirectorDenegado() {
        when(usuarioRepository.findById(3)).thenReturn(Optional.of(tecnicoDme));
        when(unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc()).thenReturn(List.of());
        when(declaracionJuradaRepository.findByGestionOrderByFechaFirmaDigitalDesc(2026)).thenReturn(List.of());
        when(usuarioRepository.findByRolAndMarcaBajaFalseOrderByApellidosAsc(4)).thenReturn(List.of());

        ResumenCumplimientoGestionDTO resumenDme = service.obtenerCumplimientoPorGestion(2026, 3);
        assertNotNull(resumenDme);
        assertEquals(0, resumenDme.getTotalUnidadesEducativas());

        when(usuarioRepository.findById(40)).thenReturn(Optional.of(directorUe));
        assertThrows(SecurityException.class, () -> service.obtenerCumplimientoPorGestion(2026, 40));
        assertThrows(SecurityException.class, () -> service.obtenerCumplimientoPorGestion(2026, null));
    }

    @Test
    @DisplayName("UBM (Rol 1) envía recordatorio al Director Titular en estado NO_PRESENTO y registra en bitácora")
    void enviarRecordatorioDeclaracion_ubmEnviaNotificacionYRegistraBitacora() {
        UnidadEducativa ue = crearUe(20, "80730020", "U.E. Republica de Francia", 1, 40, false);
        directorUe.setUnidadEducativa(ue);

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
        when(unidadEducativaRepository.findById(20)).thenReturn(Optional.of(ue));
        when(usuarioRepository.findById(40)).thenReturn(Optional.of(directorUe));
        when(declaracionJuradaRepository.findByUnidadEducativa_IdUeAndGestion(20, 2026)).thenReturn(List.of());

        CumplimientoDeclaracionUeDTO resultado = service.enviarRecordatorioDeclaracion(20, 2026, 1);

        assertEquals("NO_PRESENTO", resultado.getEstadoCumplimiento());
        assertEquals(20, resultado.getIdUe());

        ArgumentCaptor<NotificacionCreateDTO> notifCaptor = ArgumentCaptor.forClass(NotificacionCreateDTO.class);
        verify(notificacionService).crearNotificacion(notifCaptor.capture());
        assertEquals(40, notifCaptor.getValue().getUsuarioDestino());
        assertTrue(notifCaptor.getValue().getMensajeAlerta().contains("2026"));
        assertTrue(notifCaptor.getValue().getMensajeAlerta().contains("Republica de Francia"));

        ArgumentCaptor<BitacoraCreateDTO> bitCaptor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
        verify(bitacoraAuditoriaService).registrarEvento(bitCaptor.capture());
        assertEquals("RECORDATORIO_DECLARACION_UBM", bitCaptor.getValue().getAccionRealizada());
        assertEquals(1, bitCaptor.getValue().getIdUsuario());
    }

    @Test
    @DisplayName("Recordatorio rechazado (HTTP 400) si la U.E. ya tiene declaración SELLADA_UBM en la gestión")
    void enviarRecordatorioDeclaracion_rechazaSiYaEstaSelladaUbm() {
        UnidadEducativa ue = crearUe(21, "80730021", "U.E. Piloto", 1, 40, false);
        DeclaracionJurada dSellada = crearDeclaracion(200, ue, 2026, 4, true);

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
        when(unidadEducativaRepository.findById(21)).thenReturn(Optional.of(ue));
        when(usuarioRepository.findById(40)).thenReturn(Optional.of(directorUe));
        when(declaracionJuradaRepository.findByUnidadEducativa_IdUeAndGestion(21, 2026)).thenReturn(List.of(dSellada));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.enviarRecordatorioDeclaracion(21, 2026, 1));
        assertTrue(ex.getMessage().contains("ya cuenta con una Declaración Jurada sellada"));
        verify(notificacionService, never()).crearNotificacion(any());
        verify(bitacoraAuditoriaService, never()).registrarEvento(any());
    }

    @Test
    @DisplayName("RBAC: DME (Rol 3) y Director (Rol 4) NO pueden enviar recordatorios (HTTP 403)")
    void enviarRecordatorioDeclaracion_rbacSoloUbm() {
        when(usuarioRepository.findById(3)).thenReturn(Optional.of(tecnicoDme));
        when(usuarioRepository.findById(40)).thenReturn(Optional.of(directorUe));

        assertThrows(SecurityException.class, () -> service.enviarRecordatorioDeclaracion(20, 2026, 3));
        assertThrows(SecurityException.class, () -> service.enviarRecordatorioDeclaracion(20, 2026, 40));
        verify(notificacionService, never()).crearNotificacion(any());
    }
}
