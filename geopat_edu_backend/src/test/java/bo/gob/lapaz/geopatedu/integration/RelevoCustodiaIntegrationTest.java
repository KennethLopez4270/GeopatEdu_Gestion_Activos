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
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.CatalogoBienRepository;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.IniciarRelevoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionRelevoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class RelevoCustodiaIntegrationTest {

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
    private RelevoCustodiaRepository relevoCustodiaRepository;

    @Autowired
    private JwtService jwtService;

    private String bearer(Usuario usuario) {
        return "Bearer " + jwtService.generarToken(usuario);
    }

    @Test
    @DisplayName("Flujo de integracion E2E: Iniciar relevo -> Subir acta -> Resolver por UBM con verificacion HTTP")
    void testFlujoCompletoRelevoCustodia_E2E() throws Exception {
        long ts = System.currentTimeMillis();

        // 1. Crear estructura de infraestructura
        Subalcaldia sub = new Subalcaldia();
        sub.setNombreSubalcaldia("Macrodistrito Sur " + ts);
        sub = subalcaldiaRepository.save(sub);

        DistritoMunicipal dist = new DistritoMunicipal();
        dist.setNumeroDistrito(15);
        dist.setSubalcaldia(sub);
        dist = distritoMunicipalRepository.save(dist);

        SieInfraestructura infra = new SieInfraestructura();
        infra.setCodigoSieInfraestructura("SIE-REL-" + ts);
        infra.setNombreEdificio("Edificio Escolar Transicion " + ts);
        infra.setAreaPoligonoGps("POLYGON((-68.135 -16.495, -68.130 -16.495, -68.130 -16.500, -68.135 -16.500, -68.135 -16.495))");
        infra.setDistritoMunicipal(dist);
        infra.setMarcaBaja(false);
        infra.setFechaCreacion(LocalDateTime.now());
        infra = sieInfraestructuraRepository.save(infra);

        // 2. Crear usuarios: Director Saliente, Director Entrante y Administrador UBM
        Usuario saliente = new Usuario();
        saliente.setCarnetIdentidad("CI-SAL-" + ts);
        saliente.setNombres("Victor Saliente");
        saliente.setApellidos("Mamani " + ts);
        saliente.setRol(4);
        saliente.setContrasenaHash(passwordEncoder.encode("Secret123!"));
        saliente.setMarcaBaja(false);
        saliente = usuarioRepository.save(saliente);

        Usuario entrante = new Usuario();
        entrante.setCarnetIdentidad("CI-ENT-" + ts);
        entrante.setNombres("Ramiro Entrante");
        entrante.setApellidos("Quispe " + ts);
        entrante.setRol(4);
        entrante.setContrasenaHash(passwordEncoder.encode("Secret123!"));
        entrante.setMarcaBaja(false);
        entrante = usuarioRepository.save(entrante);

        Usuario ubm = new Usuario();
        ubm.setCarnetIdentidad("CI-UBM-" + ts);
        ubm.setNombres("Administrador");
        ubm.setApellidos("UBM Test " + ts);
        ubm.setRol(1);
        ubm.setContrasenaHash(passwordEncoder.encode("Secret123!"));
        ubm.setMarcaBaja(false);
        ubm = usuarioRepository.save(ubm);

        // 3. Crear Unidad Educativa con el Director Saliente como Titular Inicial
        UnidadEducativa ue = new UnidadEducativa();
        ue.setCodigoSieAcademico("UE-REL-" + ts);
        ue.setNombreColegio("Colegio Relevo Custodia " + ts);
        ue.setTurno(1);
        ue.setNivelEducativo(2);
        ue.setCantidadEstudiantes(320);
        ue.setSieInfraestructura(infra);
        ue.setUsuarioDirectorTitularActual(saliente.getIdUsuario());
        ue.setMarcaBaja(false);
        ue.setFechaCreacion(LocalDateTime.now());
        ue = unidadEducativaRepository.save(ue);

        saliente.setUnidadEducativa(ue);
        saliente = usuarioRepository.save(saliente);

        // 4. Crear Ambiente, Catalogo y Activo Fijo bajo custodia del saliente
        Ambiente amb = new Ambiente();
        amb.setNombreAmbiente("Aula 101 - Relevo " + ts);
        amb.setTipoUso(1);
        amb.setCategoriaEspacio(1);
        amb.setNivelEscolar(2);
        amb.setCapacidadAlumnos(30);
        amb.setSieInfraestructura(infra);
        amb.setUnidadEducativa(ue);
        amb.setMarcaBaja(false);
        amb.setFechaCreacion(LocalDateTime.now());
        amb = ambienteRepository.save(amb);

        CatalogoBien cat = new CatalogoBien();
        cat.setCodigoClasificador("CAT-" + ts);
        cat.setNombreBien("Pupitre Escolar Relevo " + ts);
        cat.setDescripcion("Mueble escolar para prueba de integracion");
        cat.setCategoria(1);
        cat.setMarcaBaja(false);
        cat.setFechaCreacion(LocalDateTime.now());
        cat = catalogoBienRepository.save(cat);

        ActivoFijo activo = new ActivoFijo();
        activo.setCodigoPatrimonial("PAT-REL-" + ts);
        activo.setAmbiente(amb);
        activo.setCatalogoBien(cat);
        activo.setUsuarioCustodio(saliente.getIdUsuario());
        activo.setEstadoFisico(701);
        activo.setEstadoLegal(801);
        activo.setOrigenAdquisicion(601);
        activo.setEsOperativo(true);
        activo.setMarcaBaja(false);
        activo.setFechaCreacion(LocalDateTime.now());
        activo = activoFijoRepository.save(activo);

        // ETAPA 1: Iniciar relevo de custodia por HTTP
        IniciarRelevoDTO iniciarDto = IniciarRelevoDTO.builder()
                .idUe(ue.getIdUe())
                .idUsuarioSaliente(saliente.getIdUsuario())
                .idUsuarioEntrante(entrante.getIdUsuario())
                .observaciones("Traspaso formal de inventario por cambio de gestion directiva")
                .build();

        MvcResult iniciarRes = mockMvc.perform(post("/api/trazabilidad/relevos/iniciar")
                        .header("Authorization", bearer(saliente))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(iniciarDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idRelevo").isNumber())
                .andExpect(jsonPath("$.estadoRelevo").value("PENDIENTE_FIRMA"))
                .andExpect(jsonPath("$.idUsuarioSaliente").value(saliente.getIdUsuario()))
                .andExpect(jsonPath("$.idUsuarioEntrante").value(entrante.getIdUsuario()))
                .andReturn();

        JsonNode iniciarJson = objectMapper.readTree(iniciarRes.getResponse().getContentAsString());
        int idRelevo = iniciarJson.get("idRelevo").asInt();
        int idMovimiento = iniciarJson.get("idMovimiento").asInt();

        // ETAPA 2: Subir acta firmada por HTTP
        MockMultipartFile actaFile = new MockMultipartFile(
                "archivoFirmado",
                "acta_firmada_relevo.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "%PDF-1.4 Mock acta firmada y sellada con firmas de directores".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/trazabilidad/relevos/{idMovimiento}/subir-acta-firmada", idMovimiento)
                        .file(actaFile)
                        .header("Authorization", bearer(saliente))
                        .with(request -> {
                            request.setMethod("PATCH");
                            return request;
                        }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idRelevo").value(idRelevo))
                .andExpect(jsonPath("$.estadoRelevo").value("EN_VALIDACION_UBM"));

        // ETAPA 3: Dictaminar resolucion UBM (Aprobacion) por HTTP con PDF contrafirmado (3 firmas)
        ResolucionRelevoDTO resolucionDto = ResolucionRelevoDTO.builder()
                .idUsuarioUbm(ubm.getIdUsuario())
                .aprobado(true)
                .nroResolucion("RES-UBM-2026-REL-" + ts)
                .observaciones("Homologacion formal del padron de activos escolares")
                .actaContrafirmadaBase64(java.util.Base64.getEncoder().encodeToString(
                        "%PDF-1.4 Acta de relevo contrafirmada con las 3 firmas oficiales UBM".getBytes(StandardCharsets.UTF_8)))
                .build();

        mockMvc.perform(patch("/api/trazabilidad/relevos/{idMovimiento}/resolver-ubm", idMovimiento)
                        .header("Authorization", bearer(ubm))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resolucionDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idRelevo").value(idRelevo))
                .andExpect(jsonPath("$.estadoRelevo").value("APROBADO_FINAL"));

        // ETAPA 4: Verificacion por HTTP de los efectos institucionales
        // 4A. Contexto directivo del Entrante (ahora es Titular con acceso pleno)
        mockMvc.perform(get("/api/trazabilidad/relevos/mi-contexto-directivo")
                        .header("Authorization", bearer(entrante))
                        .param("idUsuario", entrante.getIdUsuario().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idUsuario").value(entrante.getIdUsuario()))
                .andExpect(jsonPath("$.ueEntranteTitular.idUe").value(ue.getIdUe()))
                .andExpect(jsonPath("$.ueEntranteTitular.accesoPleno").value(true))
                .andExpect(jsonPath("$.tieneDobleJurisdiccion").value(false))
                .andExpect(jsonPath("$.ueSalienteEnRelevo").doesNotExist());

        // 4B. Contexto directivo del Saliente (relevo APROBADO_FINAL -> ya no figura como saliente)
        mockMvc.perform(get("/api/trazabilidad/relevos/mi-contexto-directivo")
                        .header("Authorization", bearer(saliente))
                        .param("idUsuario", saliente.getIdUsuario().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idUsuario").value(saliente.getIdUsuario()))
                .andExpect(jsonPath("$.ueSalienteEnRelevo").doesNotExist());

        // 4C. Consulta HTTP de activos del Director Entrante: debe incluir el activo transferido
        mockMvc.perform(get("/api/inventario/activos/director/{idDirector}", entrante.getIdUsuario())
                        .header("Authorization", bearer(entrante)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.idActivo == " + activo.getIdActivo() + ")].usuarioCustodio")
                        .value(entrante.getIdUsuario()));

        // 4D. Verificacion directa de persistencia y consistencia en base de datos H2
        UnidadEducativa ueDb = unidadEducativaRepository.findById(ue.getIdUe()).orElseThrow();
        assertEquals(entrante.getIdUsuario(), ueDb.getUsuarioDirectorTitularActual(),
                "El titular de la Unidad Educativa debe ser el Director Entrante");

        Usuario entranteDb = usuarioRepository.findById(entrante.getIdUsuario()).orElseThrow();
        assertNotNull(entranteDb.getUnidadEducativa());
        assertEquals(ue.getIdUe(), entranteDb.getUnidadEducativa().getIdUe(),
                "La Unidad Educativa del entrante debe haberse actualizado a la nueva UE");

        Usuario salienteDb = usuarioRepository.findById(saliente.getIdUsuario()).orElseThrow();
        assertNull(salienteDb.getUnidadEducativa(),
                "El id_ue del saliente debe quedar null al haberse relevado su unica UE");
        assertFalse(salienteDb.getMarcaBaja(),
                "El director saliente NO debe ser dado de baja del sistema");

        ActivoFijo activoDb = activoFijoRepository.findById(activo.getIdActivo()).orElseThrow();
        assertEquals(entrante.getIdUsuario(), activoDb.getUsuarioCustodio(),
                "La custodia del activo fisico debe pertenecer al Director Entrante");
    }
}
