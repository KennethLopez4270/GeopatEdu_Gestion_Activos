package bo.gob.lapaz.geopatedu.integration;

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
import bo.gob.lapaz.geopatedu.inventario.dto.DeficitMobiliarioDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionAprobarRegistrarDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionConfirmarRecepcionDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionValidarActaDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudDotacionCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.CatalogoBienRepository;
import bo.gob.lapaz.geopatedu.inventario.service.CatalogoActivoService;
import bo.gob.lapaz.geopatedu.inventario.util.CodigoPatrimonialGenerator;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class CicloDotacionOficioIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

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
    private UsuarioRepository usuarioRepository;

    @Autowired
    private CatalogoActivoService catalogoActivoService;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    private String bearer(Usuario usuario) {
        return "Bearer " + jwtService.generarToken(usuario);
    }

    @org.junit.jupiter.api.BeforeEach
    void reiniciarSecuenciasH2() {
        try {
            jdbcTemplate.execute("ALTER TABLE sie_infraestructura ALTER COLUMN id_sie_infraestructura RESTART WITH 1000");
            jdbcTemplate.execute("ALTER TABLE unidades_educativas ALTER COLUMN id_ue RESTART WITH 1000");
            jdbcTemplate.execute("ALTER TABLE ambientes ALTER COLUMN id_ambiente RESTART WITH 1000");
            jdbcTemplate.execute("ALTER TABLE catalogo_bienes ALTER COLUMN id_catalogo RESTART WITH 1000");
            jdbcTemplate.execute("ALTER TABLE usuarios ALTER COLUMN id_usuario RESTART WITH 1000");
            jdbcTemplate.execute("ALTER TABLE solicitudes_dotacion ALTER COLUMN id_solicitud_dotacion RESTART WITH 1000");
            jdbcTemplate.execute("ALTER TABLE activos_fijos ALTER COLUMN id_activo RESTART WITH 1000");
        } catch (Exception e) {
            // Ignorado si no aplica en algún perfil
        }
    }

    @Test
    @DisplayName("PI-DOT-01: Ciclo de vida completo de dotación de oficio (50 pupitres) -> Registro Activos con Luhn 15 y actualización del semáforo")
    void testCicloCompletoDotacionOficio50BienesYSemaforo() throws Exception {
        // 1. Datos aislados de infraestructura y actores
        DistritoMunicipal distSaved = distritoMunicipalRepository.findAll().stream().findFirst().orElseGet(() -> {
            Subalcaldia sub = new Subalcaldia();
            sub.setNombreSubalcaldia("Macrodistrito Test");
            Subalcaldia subSaved = subalcaldiaRepository.save(sub);

            DistritoMunicipal dist = new DistritoMunicipal();
            dist.setNumeroDistrito(1);
            dist.setSubalcaldia(subSaved);
            return distritoMunicipalRepository.save(dist);
        });

        SieInfraestructura infra = new SieInfraestructura();
        infra.setCodigoSieInfraestructura("SIE-OFICIO-999");
        infra.setNombreEdificio("Unidad Educativa Modelo San Pedro");
        infra.setAreaPoligonoGps("POLYGON((-68.13 -16.49, -68.12 -16.49, -68.12 -16.50, -68.13 -16.50, -68.13 -16.49))");
        infra.setDistritoMunicipal(distSaved);
        infra.setMarcaBaja(false);
        infra.setFechaCreacion(LocalDateTime.now());
        SieInfraestructura infraSaved = sieInfraestructuraRepository.save(infra);

        UnidadEducativa ue = new UnidadEducativa();
        ue.setCodigoSieAcademico("UE-OFICIO-9001");
        ue.setNombreColegio("Colegio San Pedro Central");
        ue.setTurno(1);
        ue.setNivelEducativo(2);
        ue.setCantidadEstudiantes(100); // Matrícula = 100 estudiantes
        ue.setSieInfraestructura(infraSaved);
        ue.setMarcaBaja(false);
        ue.setFechaCreacion(LocalDateTime.now());
        UnidadEducativa ueSaved = unidadEducativaRepository.save(ue);

        Usuario director = new Usuario();
        director.setCarnetIdentidad("8881001");
        director.setNombres("Fernando");
        director.setApellidos("Director Titular");
        director.setRol(4);
        director.setUnidadEducativa(ueSaved);
        director.setContrasenaHash(passwordEncoder.encode("Password123!"));
        director.setMarcaBaja(false);
        Usuario dirSaved = usuarioRepository.save(director);

        ueSaved.setUsuarioDirectorTitularActual(dirSaved.getIdUsuario());
        ueSaved = unidadEducativaRepository.save(ueSaved);

        Usuario ubm = new Usuario();
        ubm.setCarnetIdentidad("8881002");
        ubm.setNombres("Gonzalo");
        ubm.setApellidos("Administrador UBM");
        ubm.setRol(1);
        ubm.setContrasenaHash(passwordEncoder.encode("Password123!"));
        ubm.setMarcaBaja(false);
        Usuario ubmSaved = usuarioRepository.save(ubm);

        Usuario dme = new Usuario();
        dme.setCarnetIdentidad("8881003");
        dme.setNombres("Patricia");
        dme.setApellidos("Planificadora DME");
        dme.setRol(3);
        dme.setContrasenaHash(passwordEncoder.encode("Password123!"));
        dme.setMarcaBaja(false);
        Usuario dmeSaved = usuarioRepository.save(dme);

        Ambiente aula = new Ambiente();
        aula.setNombreAmbiente("Aula 201 - Secundaria");
        aula.setTipoUso(1); // Exclusivo
        aula.setCategoriaEspacio(1);
        aula.setNivelEscolar(3);
        aula.setCapacidadAlumnos(50);
        aula.setSieInfraestructura(infraSaved);
        aula.setUnidadEducativa(ueSaved);
        aula.setMarcaBaja(false);
        aula.setFechaCreacion(LocalDateTime.now());
        Ambiente aulaSaved = ambienteRepository.save(aula);

        CatalogoBien catPupitre = new CatalogoBien();
        catPupitre.setCodigoClasificador("32100-PUP-OF");
        catPupitre.setNombreBien("Pupitre Pedagógico Regulable");
        catPupitre.setDescripcion("Pupitre individual de estructura metálica");
        catPupitre.setCategoria(1); // 1 = Mobiliario
        catPupitre.setMarcaBaja(false);
        catPupitre.setFechaCreacion(LocalDateTime.now());
        CatalogoBien catPupitreSaved = catalogoBienRepository.save(catPupitre);

        // Ítem de categoría tecnológica para verificar que el semáforo no lo confunde
        CatalogoBien catCompu = new CatalogoBien();
        catCompu.setCodigoClasificador("32200-PC-OF");
        catCompu.setNombreBien("Computadora de Escritorio Core i7");
        catCompu.setDescripcion("Equipo informático para sala de computación");
        catCompu.setCategoria(2); // 2 = Tecnológico
        catCompu.setMarcaBaja(false);
        catCompu.setFechaCreacion(LocalDateTime.now());
        CatalogoBien catCompuSaved = catalogoBienRepository.save(catCompu);

        // 2. Registrar 3 computadoras operativas previas en el edificio (no deben contar como mobiliario)
        for (int i = 1; i <= 3; i++) {
            ActivoFijo compu = new ActivoFijo();
            compu.setCodigoPatrimonial("1099990000000" + i + "0");
            compu.setOrigenAdquisicion(1);
            compu.setEstadoFisico(1);
            compu.setEstadoLegal(1);
            compu.setEsOperativo(true);
            compu.setMarcaBaja(false);
            compu.setAmbiente(aulaSaved);
            compu.setCatalogoBien(catCompuSaved);
            compu.setUsuarioCustodio(dirSaved.getIdUsuario());
            compu.setFechaCreacion(LocalDateTime.now());
            activoFijoRepository.save(compu);
        }

        // Semáforo inicial: 0 mobiliario operativo vs 100 estudiantes => déficit de -100
        DeficitMobiliarioDTO semaforoInicial = catalogoActivoService.calcularDeficitPorInfraestructura(infraSaved.getIdSieInfraestructura());
        assertNotNull(semaforoInicial);
        assertEquals(0L, semaforoInicial.getTotalMobiliarioOperativo(), "Las computadoras no deben sumarse al mobiliario pedagógico");
        assertEquals(100, semaforoInicial.getMatriculaMaximaTurno());
        assertEquals(-100L, semaforoInicial.getDiferenciaDeficitSuperavit());
        assertEquals("DEFICIT_CRITICO", semaforoInicial.getEstadoSemaforo());

        // 3. PASO 1: Registrar Dotación Directa de Oficio por DME (50 pupitres)
        SolicitudDotacionCreateDTO oficioReq = SolicitudDotacionCreateDTO.builder()
                .idUe(ueSaved.getIdUe())
                .idCatalogo(catPupitreSaved.getIdCatalogo())
                .cantidad(50)
                .descripcionPedido("Dotación de oficio por plan territorial de equipamiento municipal")
                .usuarioDirector(dirSaved.getIdUsuario())
                .usuarioSolicitante(dmeSaved.getIdUsuario())
                .build();

        MvcResult postOficioRes = mockMvc.perform(post("/api/inventario/dotaciones/oficio")
                        .header("Authorization", bearer(dmeSaved))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(oficioReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idSolicitudDotacion").isNumber())
                .andExpect(jsonPath("$.tipoOrigen").value(2)) // 2 = De Oficio (DME)
                .andExpect(jsonPath("$.estadoFlujo").value(2)) // Inicia en 2 = Derivado a UBM
                .andExpect(jsonPath("$.cantidad").value(50))
                .andExpect(jsonPath("$.idCatalogo").value(catPupitreSaved.getIdCatalogo()))
                .andReturn();

        JsonNode oficioJson = objectMapper.readTree(postOficioRes.getResponse().getContentAsString());
        int idDotacion = oficioJson.get("idSolicitudDotacion").asInt();

        // 4. PASO 2: Aprobación y Registro de Activos por Administrador UBM
        DotacionAprobarRegistrarDTO aprobarReq = DotacionAprobarRegistrarDTO.builder()
                .usuarioUbm(ubmSaved.getIdUsuario())
                .idCatalogo(catPupitreSaved.getIdCatalogo())
                .idAmbienteDestino(aulaSaved.getIdAmbiente())
                .cantidad(50)
                .marca("GAMLP Oficial")
                .modelo("Estándar 2026")
                .color("Azul Institucional")
                .observaciones("Dotación ejecutada conforme a orden DME")
                .build();

        MvcResult aprobarRes = mockMvc.perform(post("/api/inventario/dotaciones/" + idDotacion + "/aprobar-y-registrar")
                        .header("Authorization", bearer(ubmSaved))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(aprobarReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoFlujo").value(3)) // 3 = Aprobado
                .andExpect(jsonPath("$.cantidadEntregada").value(50))
                .andExpect(jsonPath("$.numeroActaAsignacion").isString())
                .andReturn();

        // 5. Verificar en Base de Datos que los 50 activos fueron creados y enlazados a la dotación
        List<ActivoFijo> activosDotados = activoFijoRepository.findBySolicitudDotacion_IdSolicitudDotacion(idDotacion);
        assertEquals(50, activosDotados.size(), "Deben generarse exactamente 50 activos fijos en la base de datos");

        for (ActivoFijo activo : activosDotados) {
            assertNotNull(activo.getCodigoPatrimonial());
            assertEquals(15, activo.getCodigoPatrimonial().length(), "Cada código patrimonial debe tener exactamente 15 dígitos");
            assertTrue(CodigoPatrimonialGenerator.esValido15Digitos(activo.getCodigoPatrimonial()),
                    "El código " + activo.getCodigoPatrimonial() + " debe cumplir con el algoritmo de Luhn GAMLP");
            assertEquals(catPupitreSaved.getIdCatalogo(), activo.getCatalogoBien().getIdCatalogo(),
                    "El activo debe haberse generado con el ítem de catálogo solicitado");
            assertTrue(activo.getEsOperativo());
            org.junit.jupiter.api.Assertions.assertFalse(activo.getMarcaBaja());
            assertEquals(2, activo.getEstadoLegal(), "Los activos fijos deben crearse en estadoLegal=2 (transitorio)");
            assertEquals(aulaSaved.getIdAmbiente(), activo.getAmbiente().getIdAmbiente());
            assertEquals(dirSaved.getIdUsuario(), activo.getUsuarioCustodio(),
                    "El custodio debe asignarse al Director de la unidad beneficiaria");
            assertEquals(idDotacion, activo.getSolicitudDotacion().getIdSolicitudDotacion(),
                    "El activo debe estar vinculado a la solicitud de dotación");
        }

        // 6. Verificar que el semáforo AÚN NO cuenta los activos transitorios (estadoLegal = 2)
        DeficitMobiliarioDTO semaforoTransitorio = catalogoActivoService.calcularDeficitPorInfraestructura(infraSaved.getIdSieInfraestructura());
        assertEquals(0L, semaforoTransitorio.getTotalMobiliarioOperativo(), "El semáforo no debe contar activos transitorios en estadoLegal=2");
        assertEquals(-100L, semaforoTransitorio.getDiferenciaDeficitSuperavit());

        // 7. PASO 3: Director sube el acta firmada
        DotacionConfirmarRecepcionDTO recReq = DotacionConfirmarRecepcionDTO.builder()
                .usuarioDirector(dirSaved.getIdUsuario())
                .actaFirmadaBase64("data:application/pdf;base64,JVBERi0xLjQKJVRyYW1pdGVEb3RhY2lvbg==")
                .build();

        mockMvc.perform(patch("/api/inventario/dotaciones/" + idDotacion + "/confirmar-recepcion-director")
                        .header("Authorization", bearer(dirSaved))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(recReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoFlujo").value(5)) // 5 = Acta Firmada en Validación UBM
                .andExpect(jsonPath("$.tieneActaFirmada").value(true));

        // Verificar descarga del acta firmada por el nuevo endpoint
        mockMvc.perform(get("/api/inventario/dotaciones/" + idDotacion + "/acta-firmada")
                        .header("Authorization", bearer(dirSaved)))
                .andExpect(status().isOk())
                .andExpect(result -> assertEquals("application/pdf", result.getResponse().getContentType()));

        // 8. PASO 4: UBM valida y APRUEBA formalmente el acta adjuntando PDF contrafirmado (ambas firmas)
        String actaContrafirmadaBase64 = "data:application/pdf;base64,"
                + java.util.Base64.getEncoder().encodeToString("%PDF-1.4\n%Acta Contrafirmada Director + UBM\n%%EOF".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        DotacionValidarActaDTO validarReq = DotacionValidarActaDTO.builder()
                .decision("APROBAR")
                .motivo("Acta de dotación revisada y conforme con sellos de dirección y UBM")
                .usuarioUbm(ubmSaved.getIdUsuario())
                .actaContrafirmadaBase64(actaContrafirmadaBase64)
                .build();

        mockMvc.perform(patch("/api/inventario/dotaciones/" + idDotacion + "/validar-acta-ubm")
                        .header("Authorization", bearer(ubmSaved))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validarReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoFlujo").value(7)) // 7 = Concluida / Consolidada por UBM
                .andExpect(jsonPath("$.cantidadEntregada").value(50));

        // 9. Verificar que los activos ahora pasaron a estadoLegal = 1
        List<ActivoFijo> activosConsolidados = activoFijoRepository.findBySolicitudDotacion_IdSolicitudDotacion(idDotacion);
        for (ActivoFijo a : activosConsolidados) {
            assertEquals(1, a.getEstadoLegal(), "Los activos fijos deben pasar a estadoLegal=1 (Consolidado)");
        }

        // 10. Verificar que el semáforo AHORA SÍ subió exactamente en 50 unidades de mobiliario operativo
        DeficitMobiliarioDTO semaforoFinal = catalogoActivoService.calcularDeficitPorInfraestructura(infraSaved.getIdSieInfraestructura());
        assertNotNull(semaforoFinal);
        assertEquals(50L, semaforoFinal.getTotalMobiliarioOperativo(), "El mobiliario operativo consolidado debe subir exactamente en 50");
        assertEquals(100, semaforoFinal.getMatriculaMaximaTurno());
        assertEquals(-50L, semaforoFinal.getDiferenciaDeficitSuperavit(), "El déficit debe reducirse de -100 a -50");
    }
}
