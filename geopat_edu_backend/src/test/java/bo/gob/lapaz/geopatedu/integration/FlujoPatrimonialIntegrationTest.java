package bo.gob.lapaz.geopatedu.integration;

import bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraCreateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionGpsRequestDTO;
import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.DistritoMunicipal;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.Subalcaldia;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.DistritoMunicipalRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SubalcaldiaRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.dto.ActivoFijoCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudDotacionCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.CatalogoBienRepository;
import bo.gob.lapaz.geopatedu.inventario.util.CodigoPatrimonialGenerator;
import bo.gob.lapaz.geopatedu.migracion.dto.CodigoAntiguoDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.ItemHistoricoCreateDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.LoteHistoricoCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.LoginRequestDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.BitacoraAuditoriaRepository;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionJuradaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.SolicitudBajaCreateDTO;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.lowagie.text.pdf.PdfReader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class FlujoPatrimonialIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private SubalcaldiaRepository subalcaldiaRepository;

    @Autowired
    private DistritoMunicipalRepository distritoMunicipalRepository;

    @Autowired
    private SieInfraestructuraRepository sieInfraestructuraRepository;

    @Autowired
    private UnidadEducativaRepository unidadEducativaRepository;

    @Autowired
    private AmbienteRepository ambienteRepository;

    @Autowired
    private CatalogoBienRepository catalogoBienRepository;

    @Autowired
    private ActivoFijoRepository activoFijoRepository;

    @Autowired
    private BitacoraAuditoriaRepository bitacoraAuditoriaRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository historialMovimientoRepository;

    private String bearer(Usuario usuario) {
        return "Bearer " + jwtService.generarToken(usuario);
    }

    private static Subalcaldia subalcaldiaBase;
    private static DistritoMunicipal distritoBase;
    private static SieInfraestructura infraBase;
    private static UnidadEducativa ueBase;
    private static Ambiente ambienteBase;
    private static CatalogoBien catalogoBase;
    private static Usuario usuarioAdmin;
    private static Usuario usuarioDirector;
    private static Usuario usuarioDme;
    private static boolean dataInitialized = false;

    @BeforeEach
    void setupBaseData() {
        if (!dataInitialized) {
            Subalcaldia sub = new Subalcaldia();
            sub.setNombreSubalcaldia("Macrodistrito Centro");
            subalcaldiaBase = subalcaldiaRepository.save(sub);

            DistritoMunicipal dist = new DistritoMunicipal();
            dist.setNumeroDistrito(1);
            dist.setSubalcaldia(subalcaldiaBase);
            distritoBase = distritoMunicipalRepository.save(dist);

            SieInfraestructura infra = new SieInfraestructura();
            infra.setCodigoSieInfraestructura("SIE-INTEG-001");
            infra.setNombreEdificio("Unidad Educativa Central");
            infra.setAreaPoligonoGps("POLYGON((-68.135 -16.495, -68.130 -16.495, -68.130 -16.500, -68.135 -16.500, -68.135 -16.495))");
            infra.setDistritoMunicipal(distritoBase);
            infra.setMarcaBaja(false);
            infra.setFechaCreacion(LocalDateTime.now());
            infraBase = sieInfraestructuraRepository.save(infra);

            UnidadEducativa ue = new UnidadEducativa();
            ue.setCodigoSieAcademico("UE-INTEG-807301");
            ue.setNombreColegio("Colegio Nacional Simón Bolívar");
            ue.setTurno(1);
            ue.setNivelEducativo(2);
            ue.setCantidadEstudiantes(450);
            ue.setSieInfraestructura(infraBase);
            ue.setMarcaBaja(false);
            ue.setFechaCreacion(LocalDateTime.now());
            ueBase = unidadEducativaRepository.save(ue);

            Ambiente amb = new Ambiente();
            amb.setNombreAmbiente("Aula 101 - Primaria");
            amb.setTipoUso(1);
            amb.setCategoriaEspacio(1);
            amb.setNivelEscolar(2);
            amb.setCapacidadAlumnos(35);
            amb.setSieInfraestructura(infraBase);
            amb.setUnidadEducativa(ueBase);
            amb.setMarcaBaja(false);
            amb.setFechaCreacion(LocalDateTime.now());
            ambienteBase = ambienteRepository.save(amb);

            CatalogoBien cat = new CatalogoBien();
            cat.setCodigoClasificador("32100-MUEB");
            cat.setNombreBien("Pupitre Escolar Bipersonal");
            cat.setDescripcion("Pupitre bipersonal de madera y estructura de tubo");
            cat.setCategoria(1);
            cat.setMarcaBaja(false);
            cat.setFechaCreacion(LocalDateTime.now());
            catalogoBase = catalogoBienRepository.save(cat);

            Usuario admin = new Usuario();
            admin.setCarnetIdentidad("7770001");
            admin.setNombres("Carlos");
            admin.setApellidos("Administrador UBM");
            admin.setRol(1); // UBM Admin
            admin.setContrasenaHash(passwordEncoder.encode("Password123!"));
            admin.setMarcaBaja(false);
            usuarioAdmin = usuarioRepository.save(admin);

            Usuario dme = new Usuario();
            dme.setCarnetIdentidad("7770003");
            dme.setNombres("Gonzalo");
            dme.setApellidos("Director DME");
            dme.setRol(3); // Director DME
            dme.setContrasenaHash(passwordEncoder.encode("Password123!"));
            dme.setMarcaBaja(false);
            usuarioDme = usuarioRepository.save(dme);

            Usuario director = new Usuario();
            director.setCarnetIdentidad("7770002");
            director.setNombres("Roberto");
            director.setApellidos("Director Choque");
            director.setRol(4); // Director UE
            director.setUnidadEducativa(ueBase);
            director.setContrasenaHash(passwordEncoder.encode("Password123!"));
            director.setMarcaBaja(false);
            usuarioDirector = usuarioRepository.save(director);

            ueBase.setUsuarioDirectorTitularActual(usuarioDirector.getIdUsuario());
            ueBase = unidadEducativaRepository.save(ueBase);

            dataInitialized = true;
        }
    }

    @Test
    @Order(1)
    @DisplayName("PI-01: Login real con BCrypt, emisión de JWT y verificación en endpoint validar-token")
    void test01_LoginRealYValidarToken() throws Exception {
        LoginRequestDTO loginReq = new LoginRequestDTO();
        loginReq.setCarnetIdentidad("7770001");
        loginReq.setPassword("Password123!");
        loginReq.setIpOrigen("127.0.0.1");

        MvcResult loginResult = mockMvc.perform(post("/api/seguridad/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.idUsuario").value(usuarioAdmin.getIdUsuario()))
                .andExpect(jsonPath("$.rol").value(1))
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String jwtToken = loginJson.get("token").asText();
        assertNotNull(jwtToken);
        assertFalse(jwtToken.isBlank());

        // Validar token emitido mediante el endpoint institucional
        mockMvc.perform(get("/api/seguridad/usuarios/validar-token")
                        .header("Authorization", "Bearer " + jwtToken)
                        .param("token", jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valido").value(true))
                .andExpect(jsonPath("$.carnetIdentidad").value("7770001"))
                .andExpect(jsonPath("$.rol").value(1));
    }

    @Test
    @Order(2)
    @DisplayName("PI-02: Registro de infraestructura con polígono WKT y validación geocerca (dentro/fuera) por HTTP")
    void test02_RegistrarInfraestructuraYValidarGeocercaHttp() throws Exception {
        SieInfraestructuraCreateDTO nuevaInfra = SieInfraestructuraCreateDTO.builder()
                .codigoSieInfraestructura("SIE-AUTO-999")
                .nombreEdificio("Predio Escolar Miraflores")
                .areaPoligonoGps("POLYGON((-68.130 -16.500, -68.125 -16.500, -68.125 -16.505, -68.130 -16.505, -68.130 -16.500))")
                .idDistrito(distritoBase.getIdDistrito())
                .usuarioCreacion(usuarioDme.getIdUsuario())
                .build();

        MvcResult regResult = mockMvc.perform(post("/api/infraestructura/edificios")
                        .header("Authorization", bearer(usuarioDme))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(nuevaInfra)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idSieInfraestructura").isNumber())
                .andExpect(jsonPath("$.codigoSieInfraestructura").value("SIE-AUTO-999"))
                .andReturn();

        JsonNode infraJson = objectMapper.readTree(regResult.getResponse().getContentAsString());
        int idInfra = infraJson.get("idSieInfraestructura").asInt();

        // 1. Punto DENTRO de la geocerca (-16.5020, -68.1270)
        ValidacionGpsRequestDTO dentroReq = ValidacionGpsRequestDTO.builder()
                .idSieInfraestructura(idInfra)
                .latitud(-16.5020)
                .longitud(-68.1270)
                .build();

        mockMvc.perform(post("/api/infraestructura/edificios/validar-geofencing")
                        .header("Authorization", bearer(usuarioDme))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dentroReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dentroDelPerimetro").value(true));

        // 2. Punto FUERA de la geocerca (-16.6000, -68.1270)
        ValidacionGpsRequestDTO fueraReq = ValidacionGpsRequestDTO.builder()
                .idSieInfraestructura(idInfra)
                .latitud(-16.6000)
                .longitud(-68.1270)
                .build();

        mockMvc.perform(post("/api/infraestructura/edificios/validar-geofencing")
                        .header("Authorization", bearer(usuarioDme))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(fueraReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dentroDelPerimetro").value(false));
    }

    @Test
    @Order(3)
    @DisplayName("PI-03: Alta de activo con generación automática de código de 15 dígitos válido bajo Luhn")
    void test03_AltaActivoConCodigo15DigitosLuhn() throws Exception {
        ActivoFijoCreateDTO activoReq = ActivoFijoCreateDTO.builder()
                .codigoPatrimonial("") // Omitido deliberadamente para forzar generador oficial
                .origenAdquisicion(1) // Compra GAMLP
                .estadoFisico(1)      // Bueno
                .esOperativo(true)
                .usuarioCustodio(usuarioDirector.getIdUsuario())
                .estadoLegal(1)       // Activo
                .idAmbiente(ambienteBase.getIdAmbiente())
                .idCatalogo(catalogoBase.getIdCatalogo())
                .usuarioCreacion(usuarioAdmin.getIdUsuario())
                .build();

        MvcResult result = mockMvc.perform(post("/api/inventario/activos")
                        .header("Authorization", bearer(usuarioAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(activoReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoPatrimonial").isString())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        String codigoGenerado = json.get("codigoPatrimonial").asText();

        assertNotNull(codigoGenerado);
        assertEquals(15, codigoGenerado.length(), "El código patrimonial generado debe tener exactamente 15 dígitos");
        assertTrue(CodigoPatrimonialGenerator.esValido15Digitos(codigoGenerado),
                "El código generado debe ser matemáticamente válido según el algoritmo de Luhn GAMLP");

        // Verificar persistencia real en la BD H2
        ActivoFijo guardado = activoFijoRepository.findById(json.get("idActivo").asInt()).orElse(null);
        assertNotNull(guardado);
        assertEquals(codigoGenerado, guardado.getCodigoPatrimonial());
    }

    @Test
    @Order(4)
    @DisplayName("PI-04: Ciclo de vida de Dotación escolar (Crear por Director -> Derivar UBM -> Dictaminar Aprobado)")
    void test04_FlujoDotacion_CrearDerivarAprobar() throws Exception {
        SolicitudDotacionCreateDTO dotReq = SolicitudDotacionCreateDTO.builder()
                .idUe(ueBase.getIdUe())
                .idCatalogo(catalogoBase.getIdCatalogo())
                .usuarioDirector(usuarioDirector.getIdUsuario())
                .descripcionPedido("Dotación urgente de 40 mesas para primaria")
                .cantidad(40)
                .build();

        // 1. Crear
        MvcResult postRes = mockMvc.perform(post("/api/inventario/dotaciones")
                        .header("Authorization", bearer(usuarioDirector))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dotReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idSolicitudDotacion").isNumber())
                .andExpect(jsonPath("$.estadoFlujo").value(1)) // 1 = Solicitado
                .andReturn();

        int idDotacion = objectMapper.readTree(postRes.getResponse().getContentAsString())
                .get("idSolicitudDotacion").asInt();

        // 2. Derivar a UBM por Dirección de Educación (rol 3)
        mockMvc.perform(patch("/api/inventario/dotaciones/" + idDotacion + "/derivar-ubm")
                        .header("Authorization", bearer(usuarioDme))
                        .param("usuarioDirEducacion", usuarioDme.getIdUsuario().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoFlujo").value(2)); // 2 = Derivado a UBM

        // 3. Dictaminar por Administrador UBM (aprobado = true)
        mockMvc.perform(patch("/api/inventario/dotaciones/" + idDotacion + "/dictaminar")
                        .header("Authorization", bearer(usuarioAdmin))
                        .param("usuarioUbm", usuarioAdmin.getIdUsuario().toString())
                        .param("aprobado", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoFlujo").value(3)); // 3 = Aprobado
    }

    @Test
    @Order(5)
    @DisplayName("PI-05: Migración histórica con descarte de código antiguo duplicado contrastado contra BD")
    void test05_MigracionHistorica_CodigoDuplicadoDescartadoContraBd() throws Exception {
        // Lote 1: Registra código inicial "GAMLP-SISPAM-9901"
        CodigoAntiguoDTO codInicial = CodigoAntiguoDTO.builder()
                .tipoCodigo(901)
                .valorCodigo("GAMLP-SISPAM-9901")
                .build();

        ItemHistoricoCreateDTO item1 = ItemHistoricoCreateDTO.builder()
                .descripcionOriginal("Escritorio de Madera Cedro")
                .codigosAntiguos(List.of(codInicial))
                .build();

        LoteHistoricoCreateDTO lote1 = LoteHistoricoCreateDTO.builder()
                .usuarioRegistro(usuarioAdmin.getIdUsuario())
                .macrodistrito("Centro")
                .codigoSie("80730001")
                .centroEducativo("Colegio Simón Bolívar")
                .turno("Mañana")
                .nombreDirector("Roberto Choque")
                .ciDirector("7770002")
                .fechaDocumentoOriginal(LocalDateTime.now())
                .activos(List.of(item1))
                .build();

        mockMvc.perform(post("/api/migracion/historico/lotes")
                        .header("Authorization", bearer(usuarioAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(lote1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalInsertados").value(1))
                .andExpect(jsonPath("$.totalDescartadosPorAnomalia").value(0));

        // Lote 2: Envía 2 ítems: uno nuevo y uno que repite el código "GAMLP-SISPAM-9901"
        CodigoAntiguoDTO codNuevo = CodigoAntiguoDTO.builder()
                .tipoCodigo(901)
                .valorCodigo("GAMLP-SISPAM-9902")
                .build();
        ItemHistoricoCreateDTO itemNuevo = ItemHistoricoCreateDTO.builder()
                .descripcionOriginal("Estante Metálico 5 Divisiones")
                .codigosAntiguos(List.of(codNuevo))
                .build();

        ItemHistoricoCreateDTO itemDuplicado = ItemHistoricoCreateDTO.builder()
                .descripcionOriginal("Mueble Replicado con Código Existente")
                .codigosAntiguos(List.of(codInicial)) // Repite código del Lote 1
                .build();

        LoteHistoricoCreateDTO lote2 = LoteHistoricoCreateDTO.builder()
                .usuarioRegistro(usuarioAdmin.getIdUsuario())
                .macrodistrito("Centro")
                .codigoSie("80730001")
                .centroEducativo("Colegio Simón Bolívar")
                .turno("Mañana")
                .nombreDirector("Roberto Choque")
                .ciDirector("7770002")
                .fechaDocumentoOriginal(LocalDateTime.now())
                .activos(List.of(itemNuevo, itemDuplicado))
                .build();

        // El servicio debe contrastar contra la tabla codigos_antiguos_activo de la BD H2 y descartar el duplicado
        mockMvc.perform(post("/api/migracion/historico/lotes")
                        .header("Authorization", bearer(usuarioAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(lote2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalRecibidos").value(2))
                .andExpect(jsonPath("$.totalInsertados").value(1))
                .andExpect(jsonPath("$.totalDescartadosPorAnomalia").value(1));
    }

    @Test
    @Order(6)
    @DisplayName("PI-06: Solicitud de baja congela estado legal del activo y genera registro inmutable en Bitácora")
    void test06_SolicitudBaja_CongelaActivoYRegistraBitacora() throws Exception {
        // Crear un activo activo en BD
        ActivoFijo activo = new ActivoFijo();
        activo.setCodigoPatrimonial("100000000000059");
        activo.setOrigenAdquisicion(601);
        activo.setEstadoFisico(1);
        activo.setEsOperativo(true);
        activo.setUsuarioCustodio(usuarioDirector.getIdUsuario());
        activo.setEstadoLegal(1); // 1 = Activo
        activo.setAmbiente(ambienteBase);
        activo.setCatalogoBien(catalogoBase);
        activo.setMarcaBaja(false);
        activo.setFechaCreacion(LocalDateTime.now());
        activo = activoFijoRepository.save(activo);

        long bitacoraPre = bitacoraAuditoriaRepository.count();

        SolicitudBajaCreateDTO bajaReq = SolicitudBajaCreateDTO.builder()
                .idActivo(activo.getIdActivo())
                .usuarioEmisor(usuarioDirector.getIdUsuario())
                .esDirectorCustodio(true)
                .coordenadasGps("-16.4980,-68.1320")
                .observaciones("Rotura irreparable de estructura metálica por siniestro")
                .archivoFotografia("FOTOGRAFIA_RESPALDO_BINARIO".getBytes(StandardCharsets.UTF_8))
                .build();

        mockMvc.perform(post("/api/trazabilidad/movimientos/solicitud-baja")
                        .header("Authorization", bearer(usuarioDirector))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bajaReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idMovimiento").isNumber())
                .andExpect(jsonPath("$.tipoMovimiento").value(6)); // 6 = Solicitud de baja

        // Verificar congelamiento en la entidad ActivoFijo
        ActivoFijo activoActualizado = activoFijoRepository.findById(activo.getIdActivo()).orElseThrow();
        assertEquals(3, activoActualizado.getEstadoLegal(), "El activo debe transicionar a estadoLegal=3 (Congelado por trámite de baja)");
        assertFalse(activoActualizado.getEsOperativo(), "El activo debe marcarse como inoperativo");

        // Verificar registro de auditoría en Bitácora
        long bitacoraPost = bitacoraAuditoriaRepository.count();
        assertTrue(bitacoraPost > bitacoraPre, "Debe haberse persistido un evento de auditoría en la tabla bitacora_auditoria");
    }

    @Test
    @Order(7)
    @DisplayName("PI-07: Emisión de Declaración Jurada, generación de PDF y extracción de UUID verificando impresión en documento")
    void test07_EmisionDeclaracionJurada_UuidImpresoEnPdf() throws Exception {
        DeclaracionJuradaCreateDTO ddjjReq = DeclaracionJuradaCreateDTO.builder()
                .idSieInfraestructura(infraBase.getIdSieInfraestructura())
                .usuarioDirector(usuarioDirector.getIdUsuario())
                .tipoActa(1001) // Acta oficial
                .build();

        MvcResult emitResult = mockMvc.perform(post("/api/trazabilidad/declaraciones-juradas")
                        .header("Authorization", bearer(usuarioDirector))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ddjjReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idDeclaracion").isNumber())
                .andExpect(jsonPath("$.codigoVerificacionUuid").isString())
                .andReturn();

        JsonNode ddjjJson = objectMapper.readTree(emitResult.getResponse().getContentAsString());
        int idDeclaracion = ddjjJson.get("idDeclaracion").asInt();
        String uuidEsperado = ddjjJson.get("codigoVerificacionUuid").asText();
        assertNotNull(uuidEsperado);
        assertFalse(uuidEsperado.isBlank());

        // Descargar PDF original mediante GET
        MvcResult pdfResult = mockMvc.perform(get("/api/trazabilidad/declaraciones-juradas/" + idDeclaracion + "/pdf-original")
                        .header("Authorization", bearer(usuarioDirector)))
                .andExpect(status().isOk())
                .andReturn();

        byte[] pdfBytes = pdfResult.getResponse().getContentAsByteArray();
        assertNotNull(pdfBytes);
        assertTrue(pdfBytes.length > 500, "El binario descargado debe ser un archivo PDF válido");

        // Verificar cabecera estándar PDF
        String header = new String(pdfBytes, 0, 4, StandardCharsets.US_ASCII);
        assertEquals("%PDF", header, "El archivo debe iniciar con la firma binaria %PDF");

        // Extraer contenido con PdfReader y verificar presencia física del UUID
        PdfReader reader = new PdfReader(pdfBytes);
        assertTrue(reader.getNumberOfPages() >= 1, "El PDF generado debe contener al menos 1 página");

        byte[] pageContentBytes = reader.getPageContent(1);
        String pageContentText = new String(pageContentBytes, StandardCharsets.ISO_8859_1);

        assertTrue(pageContentText.contains(uuidEsperado),
                "El código UUID generado ('" + uuidEsperado + "') debe estar físicamente impreso en el contenido del documento PDF");
        reader.close();
    }

    @Test
    @Order(8)
    @DisplayName("PI-08: Designación de U.E. Responsable, transferencia Tipo 9 de bienes compartidos, actas por alcance y cuadre")
    void test08_ResponsableCompartido_ActasPorAlcance_Y_Cuadre() throws Exception {
        // 1. Configurar director titular en ueBase
        ueBase.setUsuarioDirectorTitularActual(usuarioDirector.getIdUsuario());
        ueBase = unidadEducativaRepository.save(ueBase);

        // 2. Crear ambiente compartido
        Ambiente ambComp = new Ambiente();
        ambComp.setNombreAmbiente("Cancha Polifuncional Compartida");
        ambComp.setTipoUso(2); // Compartido
        ambComp.setCategoriaEspacio(1);
        ambComp.setNivelEscolar(4);
        ambComp.setCapacidadAlumnos(100);
        ambComp.setSieInfraestructura(infraBase);
        ambComp.setMarcaBaja(false);
        ambComp.setFechaCreacion(LocalDateTime.now());
        ambComp = ambienteRepository.save(ambComp);

        // 3. Crear activo en ambiente compartido
        ActivoFijo activoCompartido = new ActivoFijo();
        activoCompartido.setCodigoPatrimonial("COMP-INTEG-" + System.currentTimeMillis());
        activoCompartido.setAmbiente(ambComp);
        activoCompartido.setCatalogoBien(catalogoBase);
        activoCompartido.setEstadoFisico(1);
        activoCompartido.setEstadoLegal(1);
        activoCompartido.setOrigenAdquisicion(1);
        activoCompartido.setEsOperativo(true);
        activoCompartido.setUsuarioCustodio(999); // Custodio temporal
        activoCompartido.setMarcaBaja(false);
        activoCompartido.setFechaCreacion(LocalDateTime.now());
        activoCompartido = activoFijoRepository.save(activoCompartido);

        // 4. Designar U.E. Responsable de lo compartido por UBM
        bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO desReq =
                bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO.builder()
                        .idUeResponsable(ueBase.getIdUe())
                        .usuarioUbm(usuarioAdmin.getIdUsuario())
                        .observaciones("Designación de UE Simón Bolívar como responsable de lo compartido")
                        .build();

        mockMvc.perform(put("/api/infraestructura/edificios/" + infraBase.getIdSieInfraestructura() + "/responsable-compartido")
                        .header("Authorization", bearer(usuarioAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(desReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idUeResponsable").value(ueBase.getIdUe()));

        // Verificar transferencia de custodia automática del bien compartido a usuarioDirector
        ActivoFijo activoCompActualizado = activoFijoRepository.findById(activoCompartido.getIdActivo()).orElseThrow();
        assertEquals(usuarioDirector.getIdUsuario(), activoCompActualizado.getUsuarioCustodio(),
                "La custodia del activo compartido debe transferirse al Director Titular de la UE responsable");

        // 4B. Cerrar/consolidar cualquier baja pendiente dejada por PI-06 sobre ueBase
        // (la regla patrimonial exige que no existan trámites de baja abiertos antes de emitir el Cierre Anual)
        activoFijoRepository.findByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalse(infraBase.getIdSieInfraestructura())
                .stream()
                .filter(a -> Integer.valueOf(3).equals(a.getEstadoLegal()))
                .forEach(a -> {
                    a.setMarcaBaja(true);
                    a.setEstadoLegal(4);
                    activoFijoRepository.save(a);
                });
        historialMovimientoRepository.findByTipoMovimientoOrderByFechaHoraMovimientoDesc(6)
                .stream()
                .filter(m -> m.getEstadoMovimiento() != null && List.of(1, 3, 5).contains(m.getEstadoMovimiento()))
                .forEach(m -> {
                    m.setEstadoMovimiento(4);
                    historialMovimientoRepository.save(m);
                });

        // 5. Emisión de Acta de Cierre Anual Completa (Alcance 3)
        bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionCierreAnualCreateDTO cierreReq =
                bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionCierreAnualCreateDTO.builder()
                        .idUe(ueBase.getIdUe())
                        .usuarioDirector(usuarioDirector.getIdUsuario())
                        .gestion(2027)
                        .tipoAlcance(3) // Completa
                        .observacion("Cierre total de gestión 2027")
                        .build();

        mockMvc.perform(post("/api/declaraciones/generar")
                        .header("Authorization", bearer(usuarioDirector))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cierreReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idDeclaracion").isNumber())
                .andExpect(jsonPath("$.tipoAlcance").value(3))
                .andExpect(jsonPath("$.codigoVerificacionUuid").isString());

        // 6. Consulta de Cuadre de Inventario del Edificio por UBM
        mockMvc.perform(get("/api/declaraciones/edificio/" + infraBase.getIdSieInfraestructura() + "/cuadre")
                        .header("Authorization", bearer(usuarioAdmin))
                        .param("gestion", "2027"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idSieInfraestructura").value(infraBase.getIdSieInfraestructura()))
                .andExpect(jsonPath("$.estaCuadrado").value(true))
                .andExpect(jsonPath("$.diferencia").value(0));
    }

    @Test
    @Order(9)
    @DisplayName("PI-09: Alta en aula compartida con custodio responsable, reubicación a compartido y cambio de responsable")
    void test09_AltaAulaCompartida_ReubicacionYTransferenciaResponsable() throws Exception {
        // 1. Datos propios: Edificio y dos Unidades Educativas
        SieInfraestructura infra9 = new SieInfraestructura();
        infra9.setCodigoSieInfraestructura("SIE-INTEG-009");
        infra9.setNombreEdificio("Complejo Educativo San Francisco");
        infra9.setAreaPoligonoGps("POLYGON((-68.135 -16.495, -68.130 -16.495, -68.130 -16.500, -68.135 -16.500, -68.135 -16.495))");
        infra9.setDistritoMunicipal(distritoBase);
        infra9.setMarcaBaja(false);
        infra9.setFechaCreacion(LocalDateTime.now());
        infra9 = sieInfraestructuraRepository.save(infra9);

        // Director 1 (Mañana)
        Usuario dir1 = new Usuario();
        dir1.setCarnetIdentidad("5551111-" + System.currentTimeMillis());
        dir1.setNombres("Carlos");
        dir1.setApellidos("Mendoza");
        dir1.setContrasenaHash(passwordEncoder.encode("Password123!"));
        dir1.setRol(4);
        dir1.setMarcaBaja(false);
        dir1.setFechaCreacion(LocalDateTime.now());
        dir1 = usuarioRepository.save(dir1);

        UnidadEducativa ueManana = new UnidadEducativa();
        ueManana.setCodigoSieAcademico("UE-INTEG-SF-M-" + System.currentTimeMillis());
        ueManana.setNombreColegio("San Francisco Turno Mañana");
        ueManana.setTurno(1);
        ueManana.setNivelEducativo(2);
        ueManana.setCantidadEstudiantes(300);
        ueManana.setSieInfraestructura(infra9);
        ueManana.setUsuarioDirectorTitularActual(dir1.getIdUsuario());
        ueManana.setMarcaBaja(false);
        ueManana.setFechaCreacion(LocalDateTime.now());
        ueManana = unidadEducativaRepository.save(ueManana);
        dir1.setUnidadEducativa(ueManana);
        dir1 = usuarioRepository.save(dir1);

        // Director 2 (Tarde)
        Usuario dir2 = new Usuario();
        dir2.setCarnetIdentidad("5552222-" + System.currentTimeMillis());
        dir2.setNombres("Lucia");
        dir2.setApellidos("Rios");
        dir2.setContrasenaHash(passwordEncoder.encode("Password123!"));
        dir2.setRol(4);
        dir2.setMarcaBaja(false);
        dir2.setFechaCreacion(LocalDateTime.now());
        dir2 = usuarioRepository.save(dir2);

        UnidadEducativa ueTarde = new UnidadEducativa();
        ueTarde.setCodigoSieAcademico("UE-INTEG-SF-T-" + System.currentTimeMillis());
        ueTarde.setNombreColegio("San Francisco Turno Tarde");
        ueTarde.setTurno(2);
        ueTarde.setNivelEducativo(2);
        ueTarde.setCantidadEstudiantes(250);
        ueTarde.setSieInfraestructura(infra9);
        ueTarde.setUsuarioDirectorTitularActual(dir2.getIdUsuario());
        ueTarde.setMarcaBaja(false);
        ueTarde.setFechaCreacion(LocalDateTime.now());
        ueTarde = unidadEducativaRepository.save(ueTarde);
        dir2.setUnidadEducativa(ueTarde);
        dir2 = usuarioRepository.save(dir2);

        // Designar ueManana como responsable inicial del edificio
        infra9.setUeResponsable(ueManana);
        infra9 = sieInfraestructuraRepository.save(infra9);

        // Ambientes propios: compartido y exclusivo
        Ambiente ambCompartido = new Ambiente();
        ambCompartido.setNombreAmbiente("Gimnasio Compartido SF");
        ambCompartido.setTipoUso(2); // Compartido
        ambCompartido.setCategoriaEspacio(1);
        ambCompartido.setNivelEscolar(4);
        ambCompartido.setCapacidadAlumnos(80);
        ambCompartido.setSieInfraestructura(infra9);
        ambCompartido.setMarcaBaja(false);
        ambCompartido.setFechaCreacion(LocalDateTime.now());
        ambCompartido = ambienteRepository.save(ambCompartido);

        Ambiente ambExclusivo = new Ambiente();
        ambExclusivo.setNombreAmbiente("Laboratorio Química SF Mañana");
        ambExclusivo.setTipoUso(1); // Exclusivo
        ambExclusivo.setUnidadEducativa(ueManana);
        ambExclusivo.setCategoriaEspacio(1);
        ambExclusivo.setNivelEscolar(4);
        ambExclusivo.setCapacidadAlumnos(40);
        ambExclusivo.setSieInfraestructura(infra9);
        ambExclusivo.setMarcaBaja(false);
        ambExclusivo.setFechaCreacion(LocalDateTime.now());
        ambExclusivo = ambienteRepository.save(ambExclusivo);

        // PARTE A: Alta en aula compartida con custodio del director responsable
        bo.gob.lapaz.geopatedu.inventario.dto.ActivoFijoCreateDTO altaDto =
                bo.gob.lapaz.geopatedu.inventario.dto.ActivoFijoCreateDTO.builder()
                        .codigoPatrimonial("ALTA-COMP-" + System.currentTimeMillis())
                        .idCatalogo(catalogoBase.getIdCatalogo())
                        .idAmbiente(ambCompartido.getIdAmbiente())
                        .usuarioCustodio(999) // Custodio temporal no relevante
                        .origenAdquisicion(1)
                        .estadoFisico(1)
                        .estadoLegal(1)
                        .build();

        mockMvc.perform(post("/api/inventario/activos")
                        .header("Authorization", bearer(usuarioAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(altaDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuarioCustodio").value(dir1.getIdUsuario()));

        // PARTE B: Reubicación de exclusivo a compartido
        ActivoFijo activoEnExclusivo = new ActivoFijo();
        activoEnExclusivo.setCodigoPatrimonial("REUBIC-EXCL-" + System.currentTimeMillis());
        activoEnExclusivo.setAmbiente(ambExclusivo);
        activoEnExclusivo.setCatalogoBien(catalogoBase);
        activoEnExclusivo.setEstadoFisico(1);
        activoEnExclusivo.setEstadoLegal(1);
        activoEnExclusivo.setOrigenAdquisicion(1);
        activoEnExclusivo.setEsOperativo(true);
        activoEnExclusivo.setUsuarioCustodio(dir1.getIdUsuario());
        activoEnExclusivo.setMarcaBaja(false);
        activoEnExclusivo.setFechaCreacion(LocalDateTime.now());
        activoEnExclusivo = activoFijoRepository.save(activoEnExclusivo);

        bo.gob.lapaz.geopatedu.trazabilidad.dto.TrasladoAmbienteCreateDTO trasladoReq =
                bo.gob.lapaz.geopatedu.trazabilidad.dto.TrasladoAmbienteCreateDTO.builder()
                        .idActivo(activoEnExclusivo.getIdActivo())
                        .idAmbienteDestino(ambCompartido.getIdAmbiente())
                        .usuarioSolicitante(dir1.getIdUsuario())
                        .esDirectorCustodio(true)
                        .observaciones("Traslado a gimnasio compartido")
                        .build();

        mockMvc.perform(post("/api/trazabilidad/movimientos/traslado")
                        .header("Authorization", bearer(dir1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(trasladoReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estadoMovimiento").value(4));

        ActivoFijo activoTrasladado = activoFijoRepository.findById(activoEnExclusivo.getIdActivo()).orElseThrow();
        assertEquals(ambCompartido.getIdAmbiente(), activoTrasladado.getAmbiente().getIdAmbiente());
        assertEquals(dir1.getIdUsuario(), activoTrasladado.getUsuarioCustodio());

        // PARTE C: Cambio de responsable con transferencia Tipo 9
        bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO cambioReq =
                bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO.builder()
                        .idUeResponsable(ueTarde.getIdUe())
                        .usuarioUbm(usuarioAdmin.getIdUsuario())
                        .observaciones("Cambio de responsable a turno tarde")
                        .build();

        mockMvc.perform(put("/api/infraestructura/edificios/" + infra9.getIdSieInfraestructura() + "/responsable-compartido")
                        .header("Authorization", bearer(usuarioAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cambioReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idUeResponsable").value(ueTarde.getIdUe()));

        // Verificar que los activos en ambiente compartido ahora están a nombre de dir2
        ActivoFijo activoCompartidoActualizado = activoFijoRepository.findById(activoEnExclusivo.getIdActivo()).orElseThrow();
        assertEquals(dir2.getIdUsuario(), activoCompartidoActualizado.getUsuarioCustodio(),
                "Al cambiar la UE responsable, la custodia de activos compartidos debe transferirse a dir2");

        // Verificar que se registró movimiento Tipo 9 (Transferencia por Cambio de Responsable de Edificio)
        final Integer idActivoEsperado = activoEnExclusivo.getIdActivo();
        final Integer idDir2Esperado = dir2.getIdUsuario();
        boolean existeMovTipo9 = historialMovimientoRepository.findAll().stream()
                .anyMatch(m -> Integer.valueOf(9).equals(m.getTipoMovimiento()) &&
                               Objects.equals(m.getActivoFijo().getIdActivo(), idActivoEsperado) &&
                               Objects.equals(m.getUsuarioReceptor(), idDir2Esperado));
        assertTrue(existeMovTipo9, "Debe existir un registro de historial_movimientos con tipo 9 hacia dir2");
    }
}
