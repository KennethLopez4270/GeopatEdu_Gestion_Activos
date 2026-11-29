package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.DistritoMunicipal;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.Subalcaldia;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.inventario.dto.ReporteAsignacionesFuncionarioDTO;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.entity.DetalleActivoIncorporacion;
import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudDotacion;
import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudIncorporacion;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DeclaracionJurada;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DetalleDeclaracionActivo;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.TransferenciaCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.util.EncabezadoOficialPdfHelper;
import com.lowagie.text.Document;
import com.lowagie.text.PageSize;
import com.lowagie.text.pdf.PRStream;
import com.lowagie.text.pdf.PdfDictionary;
import com.lowagie.text.pdf.PdfName;
import com.lowagie.text.pdf.PdfObject;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeneradorPdfServiceTest {

    private GeneradorPdfService generadorPdfService;

    @BeforeEach
    void setUp() {
        generadorPdfService = new GeneradorPdfServiceImpl();
    }

    /**
     * Extrae el texto de una página (PdfTextExtractor) y concatena el contenido
     * decodificado de los
     * Form XObjects (PdfTemplate) de esa página para verificar exactamente la
     * estampa "Página X de Y".
     */
    private String extraerTextoConXObjects(PdfReader reader, int pageNum) throws Exception {
        StringBuilder sb = new StringBuilder();
        PdfTextExtractor extractor = new PdfTextExtractor(reader);
        String pageText = extractor.getTextFromPage(pageNum);
        if (pageText != null) {
            sb.append(pageText);
        }

        PdfDictionary pageDict = reader.getPageN(pageNum);
        PdfDictionary resources = pageDict != null ? pageDict.getAsDict(PdfName.RESOURCES) : null;
        PdfDictionary xObjects = resources != null ? resources.getAsDict(PdfName.XOBJECT) : null;
        if (xObjects != null) {
            for (PdfName key : xObjects.getKeys()) {
                PdfObject ref = xObjects.getDirectObject(key);
                if (ref instanceof PRStream stream && PdfName.FORM.equals(stream.getAsName(PdfName.SUBTYPE))) {
                    byte[] bytes = PdfReader.getStreamBytes(stream);
                    sb.append("\n[XOBJ:").append(new String(bytes, StandardCharsets.ISO_8859_1)).append("]");
                }
            }
        }
        return sb.toString();
    }

    private void assertPaginacionExacta(PdfReader reader, int pageNum, int expectedTotal) throws Exception {
        String texto = extraerTextoConXObjects(reader, pageNum);
        String textoPlano = new PdfTextExtractor(reader).getTextFromPage(pageNum);
        assertTrue(texto.contains("GEOPAT-EDU"),
                "La página " + pageNum + " debe incluir el pie institucional GEOPAT-EDU");
        String exacto = "Página " + pageNum + " de " + expectedTotal;
        boolean coincideDirecto = (textoPlano != null && textoPlano.contains(exacto));
        boolean coincideConXObj = texto.contains("Página " + pageNum + " de ")
                && texto.contains("(" + expectedTotal + ")Tj");
        assertTrue(coincideDirecto || coincideConXObj,
                "La página " + pageNum + " debe renderizar '" + exacto + "'. Texto extraído: " + texto);
    }

    @Test
    void testGenerarPdfDeclaracionJurada() throws Exception {
        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setCodigoSieInfraestructura("80730091");
        infra.setNombreEdificio("Edificio Escolar Copacabana 'C'");

        Ambiente ambiente = new Ambiente();
        ambiente.setIdAmbiente(1);
        ambiente.setNombreAmbiente("Laboratorio de Computación");

        CatalogoBien cat = new CatalogoBien();
        cat.setIdCatalogo(1);
        cat.setNombreBien("Computadora Portátil Core i7");

        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(10);
        activo.setCodigoPatrimonial("PAT-2026-00001");
        activo.setCatalogoBien(cat);
        activo.setAmbiente(ambiente);
        activo.setEstadoFisico(1);
        activo.setEsOperativo(true);

        DeclaracionJurada declaracion = new DeclaracionJurada();
        declaracion.setIdDeclaracion(1);
        declaracion.setCodigoVerificacionUuid("e0a12f45-6789-4bcd-8ef0-1234567890ab");
        declaracion.setTipoActa(1);
        declaracion.setUsuarioDirector(4);
        declaracion.setSieInfraestructura(infra);
        declaracion.setTotalActivosValidados(1);
        declaracion.setFechaFirmaDigital(LocalDateTime.now());
        declaracion.setEstaSellado(false);

        DetalleDeclaracionActivo det = new DetalleDeclaracionActivo();
        det.setIdDetalleDeclaracion(100);
        det.setDeclaracionJurada(declaracion);
        det.setActivoFijo(activo);
        det.setEstadoFisicoAlFirmar(1);
        det.setEsOperativoAlFirmar(true);

        byte[] pdf = generadorPdfService.generarPdfDeclaracionJurada(declaracion, List.of(det));

        assertNotNull(pdf);
        assertTrue(pdf.length > 500, "El PDF generado debe contener contenido binario real");
        String header = new String(pdf, 0, 4, StandardCharsets.US_ASCII);
        assertTrue(header.startsWith("%PDF"), "El archivo debe iniciar con la cabecera estándar %PDF");

        try (PdfReader reader = new PdfReader(pdf)) {
            assertEquals(1, reader.getNumberOfPages(), "La Declaración Jurada con 1 activo debe ser de 1 página");
            assertPaginacionExacta(reader, 1, 1);
        }
    }

    @Test
    void testGenerarPdfActaMovimiento() throws Exception {
        CatalogoBien cat = new CatalogoBien();
        cat.setIdCatalogo(2);
        cat.setNombreBien("Proyector Multimedia Epson");

        Ambiente origen = new Ambiente();
        origen.setIdAmbiente(1);
        origen.setNombreAmbiente("Dirección General");

        Ambiente destino = new Ambiente();
        destino.setIdAmbiente(2);
        destino.setNombreAmbiente("Aula 101");

        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(20);
        activo.setCodigoPatrimonial("PAT-2026-00005");
        activo.setCatalogoBien(cat);

        HistorialMovimiento movimiento = new HistorialMovimiento();
        movimiento.setIdMovimiento(15);
        movimiento.setActivoFijo(activo);
        movimiento.setTipoMovimiento(2); // Traslado
        movimiento.setEstadoMovimiento(4); // Aprobado
        movimiento.setUsuarioEmisor(4);
        movimiento.setUsuarioReceptor(5);
        movimiento.setUsuarioAutorizador(1);
        movimiento.setAmbienteOrigen(origen);
        movimiento.setAmbienteDestino(destino);
        movimiento.setCoordenadasGps("-16.4955,-68.1190");
        movimiento.setCodigoVerificacionUuid("uuid-mov-987654321");
        movimiento.setNroResolucionRespaldo("RES-UBM-2026-042");
        movimiento.setObservaciones("Reubicación técnica por inicio de ciclo escolar");
        movimiento.setFechaHoraMovimiento(LocalDateTime.now());
        movimiento.setEstaSellado(false);

        byte[] pdf = generadorPdfService.generarPdfActaMovimiento(movimiento);

        assertNotNull(pdf);
        assertTrue(pdf.length > 500, "El PDF generado debe contener contenido binario real");
        String header = new String(pdf, 0, 4, StandardCharsets.US_ASCII);
        assertTrue(header.startsWith("%PDF"), "El archivo debe iniciar con la cabecera estándar %PDF");

        try (PdfReader reader = new PdfReader(pdf)) {
            assertEquals(1, reader.getNumberOfPages());
            assertPaginacionExacta(reader, 1, 1);
        }
    }

    @Test
    void testFormularioIDotacion_ClausulasNormativasYPaginacionMultipagina() throws Exception {
        Subalcaldia sub = new Subalcaldia();
        sub.setNombreSubalcaldia("Subalcaldía Centro");
        DistritoMunicipal dm = new DistritoMunicipal();
        dm.setSubalcaldia(sub);
        SieInfraestructura infra = new SieInfraestructura();
        infra.setCodigoSieInfraestructura("80730001");
        infra.setNombreEdificio("Módulo Educativo Central");
        infra.setDistritoMunicipal(dm);

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(1);
        ue.setNombreColegio("U.E. Simón Bolívar");
        ue.setCodigoSieAcademico("80730001");
        ue.setSieInfraestructura(infra);

        Usuario director = new Usuario();
        director.setIdUsuario(4);
        director.setCarnetIdentidad("4892110 LP");
        director.setNombres("Víctor Hugo");
        director.setApellidos("Morales Mamani");

        Usuario operadorUbm = new Usuario();
        operadorUbm.setIdUsuario(1);
        operadorUbm.setNombres("Elena");
        operadorUbm.setApellidos("Quispe Vargas");

        SolicitudDotacion dot = new SolicitudDotacion();
        dot.setIdSolicitudDotacion(77);
        dot.setUnidadEducativa(ue);
        dot.setNumeroActaAsignacion("ACTA-DOT-2026-0077");
        dot.setFechaDictamen(LocalDateTime.of(2026, 6, 15, 10, 30));
        dot.setDescripcionPedido("Dotación de mobiliario escolar primario");
        dot.setMotivoDictamen("Reposición aula 1ro A");

        CatalogoBien cat = new CatalogoBien();
        cat.setCodigoClasificador("43110");
        cat.setNombreBien("Pupitre Bipersonal Escolar");
        cat.setDescripcion("Madera y fierro tubular");

        Ambiente aula = new Ambiente();
        aula.setNombreAmbiente("Aula 1ro Primaria A");

        List<ActivoFijo> activos = new ArrayList<>();
        for (int i = 1; i <= 45; i++) {
            ActivoFijo a = new ActivoFijo();
            a.setIdActivo(i);
            a.setCodigoPatrimonial(String.format("10000000000%04d", i));
            a.setCatalogoBien(cat);
            a.setAmbiente(aula);
            a.setEstadoFisico(1);
            activos.add(a);
        }

        byte[] pdf = generadorPdfService.generarPdfActaDotacion(dot, activos, director, operadorUbm,
                "Aula 1ro Primaria A");
        assertNotNull(pdf);

        try (PdfReader reader = new PdfReader(pdf)) {
            int totalPaginas = reader.getNumberOfPages();
            assertTrue(totalPaginas >= 2,
                    "Un Formulario I con 45 activos debe generar al menos 2 páginas; generó " + totalPaginas);

            StringBuilder todoTexto = new StringBuilder();
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            for (int p = 1; p <= totalPaginas; p++) {
                assertPaginacionExacta(reader, p, totalPaginas);
                todoTexto.append(extractor.getTextFromPage(p)).append("\n");
            }

            String textoCompleto = todoTexto.toString();
            assertTrue(textoCompleto.contains("FORMULARIO I (ASIGNACIÓN)"));
            assertTrue(textoCompleto.contains("INVENTARIO INDIVIDUALIZADO DE BIENES DE USO"));
            assertTrue(textoCompleto.contains("SECTOR: 3 - EDUCACIÓN"));
            assertTrue(textoCompleto.contains("ACTA-DOT-2026-0077"));
            assertTrue(textoCompleto.contains("4892110 LP"));
            assertTrue(textoCompleto.contains("TOTAL BIENES DE USO: 45"));
            // 3 cláusulas normativas obligatorias
            assertTrue(
                    textoCompleto.contains("Art. 148°") && textoCompleto.contains("D.S. 181")
                            && textoCompleto.contains("Ley N° 1178"),
                    "Debe incluir la cláusula Art. 148° D.S. 181 NB-SABS y Ley N° 1178");
            assertTrue(textoCompleto.contains(
                    "El presente formulario no constituye la totalidad de los bienes asignados al funcionario."),
                    "Debe incluir la advertencia en negrita sobre totalidad de bienes");
            assertTrue(textoCompleto.contains("ADVERTENCIA DE DEVOLUCIÓN OBLIGATORIA POR CESACIÓN O TRASLADO"),
                    "Debe incluir la cláusula de devolución obligatoria por cesación o traslado debajo de las firmas");
        }
    }

    @Test
    void testGenerarPdfReporteAsignacionesFuncionario_AgrupadoConCodigoAnteriorYMultipagina() throws Exception {
        List<ReporteAsignacionesFuncionarioDTO.ItemAsignacionDTO> itemsDot = new ArrayList<>();
        for (int i = 1; i <= 25; i++) {
            itemsDot.add(ReporteAsignacionesFuncionarioDTO.ItemAsignacionDTO.builder()
                    .codigoPatrimonial(String.format("10000000001%04d", i))
                    .codigoAnterior("-")
                    .ambienteEstado("Aula 101 · Bueno")
                    .descripcion("Pupitre Unipersonal [43110]")
                    .actaRespaldo("ACTA-DOT-2026-0010")
                    .build());
        }

        List<ReporteAsignacionesFuncionarioDTO.ItemAsignacionDTO> itemsMig = List.of(
                ReporteAsignacionesFuncionarioDTO.ItemAsignacionDTO.builder()
                        .codigoPatrimonial("100000000090001")
                        .codigoAnterior("SISPAM-88412 | BERTHIN-991")
                        .ambienteEstado("Dirección · Regular")
                        .descripcion("Escritorio Ejecutivo [43120]")
                        .actaRespaldo("LOTE-MIG-12")
                        .build(),
                ReporteAsignacionesFuncionarioDTO.ItemAsignacionDTO.builder()
                        .codigoPatrimonial("100000000090002")
                        .codigoAnterior("SISPAM-88413")
                        .ambienteEstado("Laboratorio · Bueno")
                        .descripcion("Computadora de Escritorio [43210]")
                        .actaRespaldo("LOTE-MIG-12")
                        .build());

        ReporteAsignacionesFuncionarioDTO dto = ReporteAsignacionesFuncionarioDTO.builder()
                .idUsuario(4)
                .carnetIdentidad("4892110 LP")
                .nombres("Víctor Hugo")
                .apellidos("Morales Mamani")
                .cargoSie("Director(a) de Unidad Educativa · SIE 80730001")
                .subalcaldia("Subalcaldía Centro")
                .nombreColegio("U.E. Simón Bolívar")
                .codigoSieAcademico("80730001")
                .ubicacionCompleta("EDUCACIÓN / Subalcaldía Centro / U.E. Simón Bolívar")
                .elaboradoPor("Administrador UBM")
                .fechaEmision(LocalDateTime.of(2026, 11, 26, 18, 0))
                .totalActivos(27)
                .bloques(List.of(
                        ReporteAsignacionesFuncionarioDTO.BloqueAsignacionDTO.builder()
                                .formularioRespaldo("ACTA-DOT-2026-0010")
                                .fechaAsignacion(LocalDateTime.of(2026, 5, 10, 9, 0))
                                .origenEtiqueta("Dotación GAMLP")
                                .items(itemsDot)
                                .build(),
                        ReporteAsignacionesFuncionarioDTO.BloqueAsignacionDTO.builder()
                                .formularioRespaldo("LOTE-MIG-12")
                                .fechaAsignacion(LocalDateTime.of(2026, 3, 2, 14, 30))
                                .origenEtiqueta("Migración Histórica")
                                .items(itemsMig)
                                .build()))
                .build();

        byte[] pdf = generadorPdfService.generarPdfReporteAsignacionesFuncionario(dto);
        assertNotNull(pdf);

        try (PdfReader reader = new PdfReader(pdf)) {
            int totalPaginas = reader.getNumberOfPages();
            assertTrue(totalPaginas >= 2, "Debe abarcar al menos 2 páginas con 27 activos en 2 bloques");

            StringBuilder sb = new StringBuilder();
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            for (int p = 1; p <= totalPaginas; p++) {
                assertPaginacionExacta(reader, p, totalPaginas);
                sb.append(extractor.getTextFromPage(p)).append("\n");
            }

            String texto = sb.toString().replaceAll("\\s+", " ");
            assertTrue(texto.contains("REPORTE — ASIGNACIONES POR FUNCIONARIO (DETALLADO)"));
            assertTrue(texto.contains("ACTA-DOT-2026-0010"));
            assertTrue(texto.contains("LOTE-MIG-12"));
            assertTrue(texto.contains("SISPAM-88412") && texto.contains("BERTHIN-991"),
                    "Debe renderizar el CÓDIGO ANTERIOR de activos migrados");
            assertTrue(texto.contains("Total activos asignados al funcionario: 27"));
        }
    }

    @Test
    void testGenerarPdfReporteAsignacionesFuncionario_CeroActivosVigentes() throws Exception {
        ReporteAsignacionesFuncionarioDTO dto = ReporteAsignacionesFuncionarioDTO.builder()
                .idUsuario(12)
                .carnetIdentidad("7712345 LP")
                .nombres("Ana María")
                .apellidos("Paredes Flores")
                .cargoSie("Director(a) de Unidad Educativa · SIE 80730055")
                .subalcaldia("Subalcaldía Sur")
                .nombreColegio("U.E. Calacoto")
                .codigoSieAcademico("80730055")
                .ubicacionCompleta("EDUCACIÓN / Subalcaldía Sur / U.E. Calacoto")
                .elaboradoPor("DME GAMLP")
                .fechaEmision(LocalDateTime.of(2026, 11, 26, 18, 15))
                .totalActivos(0)
                .bloques(List.of())
                .build();

        byte[] pdf = generadorPdfService.generarPdfReporteAsignacionesFuncionario(dto);
        assertNotNull(pdf);

        try (PdfReader reader = new PdfReader(pdf)) {
            assertEquals(1, reader.getNumberOfPages());
            assertPaginacionExacta(reader, 1, 1);
            String texto = new PdfTextExtractor(reader).getTextFromPage(1);
            assertTrue(texto.contains("No registra bienes muebles vigentes bajo su custodia a la fecha."));
            assertTrue(texto.contains("Total activos asignados al funcionario: 0"));
        }
    }

    private int contarImagenesEnPagina(PdfReader reader, int pageNum) {
        int count = 0;
        PdfDictionary pageDict = reader.getPageN(pageNum);
        PdfDictionary resources = pageDict != null ? pageDict.getAsDict(PdfName.RESOURCES) : null;
        PdfDictionary xObjects = resources != null ? resources.getAsDict(PdfName.XOBJECT) : null;
        if (xObjects != null) {
            for (PdfName key : xObjects.getKeys()) {
                PdfObject obj = xObjects.getDirectObject(key);
                if (obj instanceof PRStream stream && PdfName.IMAGE.equals(stream.getAsName(PdfName.SUBTYPE))) {
                    count++;
                }
            }
        }
        return count;
    }

    @Test
    void testLogosInstitucionalesEmbebidosEnTodosLosGeneradoresYFallbackSilencioso() throws Exception {
        assertTrue(EncabezadoOficialPdfHelper.tieneEscudoGamlp(), "Debe cargar /img/escudo_gamlp.jpg desde resources");
        assertTrue(EncabezadoOficialPdfHelper.tieneLogoLaPaz(), "Debe cargar /img/logo_lapaz.jpg desde resources");
        assertEquals(null, EncabezadoOficialPdfHelper.cargarRecursoSilencioso("/img/recurso_inexistente.jpg"),
                "Debe aplicar fallback silencioso si un recurso no existe");

        // Verificar fallback silencioso sin imágenes en documento real
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.LETTER);
            PdfWriter.getInstance(doc, baos);
            doc.open();
            doc.add(EncabezadoOficialPdfHelper.construirTablaEncabezado(
                    null, null, "UBM · GEOPAT-EDU", "DOCUMENTO DE PRUEBA FALLBACK", null));
            doc.close();
            try (PdfReader r = new PdfReader(baos.toByteArray())) {
                assertEquals(1, r.getNumberOfPages());
                assertEquals(0, contarImagenesEnPagina(r, 1));
                assertTrue(new PdfTextExtractor(r).getTextFromPage(1).contains("DOCUMENTO DE PRUEBA FALLBACK"));
            }
        }

        // Datos mínimos para invocar el resto de los generadores y verificar 2 logos
        // embebidos en pág. 1
        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setCodigoSieInfraestructura("80730001");
        infra.setNombreEdificio("Edificio Central");

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(1);
        ue.setNombreColegio("U.E. Simón Bolívar");
        ue.setCodigoSieAcademico("80730001");
        ue.setTurno(1);
        ue.setSieInfraestructura(infra);

        Usuario dir = new Usuario();
        dir.setIdUsuario(4);
        dir.setCarnetIdentidad("4892110 LP");
        dir.setNombres("Víctor");
        dir.setApellidos("Morales");

        DeclaracionJurada dj = new DeclaracionJurada();
        dj.setCodigoVerificacionUuid("11111111-2222-3333-4444-555555555555");
        dj.setSieInfraestructura(infra);
        dj.setUsuarioDirector(4);
        dj.setGestion(2026);
        dj.setFechaFirmaDigital(LocalDateTime.now());

        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setIdMovimiento(1);
        mov.setCodigoVerificacionUuid("uuid-test-logos");
        mov.setFechaHoraMovimiento(LocalDateTime.now());

        SolicitudDotacion dot = new SolicitudDotacion();
        dot.setIdSolicitudDotacion(5);
        dot.setUnidadEducativa(ue);
        dot.setNumeroActaAsignacion("ACTA-DOT-2026-0005");
        dot.setDescripcionPedido("Pupitres");
        dot.setCantidad(1);

        TransferenciaCustodia trf = new TransferenciaCustodia();
        trf.setCodigoActa("TRF-2026-0001");
        trf.setUeOrigen(ue);
        trf.setUeDestino(ue);
        trf.setDirectorOrigen(dir);
        trf.setDirectorDestino(dir);
        trf.setUsuarioUbm(dir);
        trf.setMotivo("Reubicación");
        trf.setFechaCreacion(LocalDateTime.now());

        ReporteAsignacionesFuncionarioDTO repDto = ReporteAsignacionesFuncionarioDTO.builder()
                .idUsuario(4).carnetIdentidad("4892110 LP").nombres("Víctor").apellidos("Morales")
                .nombreColegio("U.E. Simón Bolívar").totalActivos(0).bloques(List.of()).build();

        List<byte[]> todosLosPdfs = List.of(
                generadorPdfService.generarPdfDeclaracionJurada(dj, List.of()),
                generadorPdfService.generarPdfActaMovimiento(mov),
                generadorPdfService.generarPdfActaRelevo(mov, ue, dir, dir, List.of()),
                generadorPdfService.generarPdfDeclaracionJuradaAnual(dj, ue, dir, List.of()),
                generadorPdfService.generarPdfPadronActivos(ue, List.of()),
                generadorPdfService.generarPdfActaCustodia(ue, dir, List.of()),
                generadorPdfService.generarPdfInformeBajasDeterioro(ue, List.of()),
                generadorPdfService.generarPdfActaDotacion(dot, List.of()),
                generadorPdfService.generarPdfReporteAsignacionesFuncionario(repDto),
                generadorPdfService.generarPdfActaTransferenciaEntreUe(trf, List.of()));

        for (int i = 0; i < todosLosPdfs.size(); i++) {
            byte[] pdfBytes = todosLosPdfs.get(i);
            assertNotNull(pdfBytes);
            try (PdfReader reader = new PdfReader(pdfBytes)) {
                assertTrue(reader.getNumberOfPages() >= 1);
                assertEquals(2, contarImagenesEnPagina(reader, 1),
                        "El generador PDF #" + (i + 1)
                                + " debe incrustar ambos logos oficiales (Escudo GAMLP + Logo La Paz) en la página 1");
                assertPaginacionExacta(reader, 1, reader.getNumberOfPages());
            }
        }
    }

    @Test
    void testGenerarPdfActaIncorporacion_ConLogosPaginacionYClausulasNormativas() throws Exception {
        Subalcaldia sub = new Subalcaldia();
        sub.setNombreSubalcaldia("Subalcaldía Centro");
        DistritoMunicipal dm = new DistritoMunicipal();
        dm.setSubalcaldia(sub);
        SieInfraestructura infra = new SieInfraestructura();
        infra.setCodigoSieInfraestructura("80730001");
        infra.setNombreEdificio("Módulo Educativo Central");
        infra.setDistritoMunicipal(dm);

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(1);
        ue.setNombreColegio("U.E. Simón Bolívar");
        ue.setCodigoSieAcademico("80730001");
        ue.setSieInfraestructura(infra);

        Usuario dir = new Usuario();
        dir.setIdUsuario(4);
        dir.setCarnetIdentidad("4892110 LP");
        dir.setNombres("Víctor Hugo");
        dir.setApellidos("Morales Mamani");

        Usuario ubm = new Usuario();
        ubm.setIdUsuario(1);
        ubm.setNombres("Elena");
        ubm.setApellidos("Quispe");

        SolicitudIncorporacion sol = new SolicitudIncorporacion();
        sol.setIdSolicitudInc(12);
        sol.setUnidadEducativa(ue);
        sol.setOrigenIncorporacion(2);
        sol.setFechaRegistro(LocalDateTime.of(2026, 11, 26, 10, 0));
        sol.setObservacion("[Donante/Proveedor: Fundación Suyana | Fecha Acta: 2026-11-20] Donación de mobiliario");

        CatalogoBien cat = new CatalogoBien();
        cat.setCodigoClasificador("43110");
        cat.setNombreBien("Pupitre Unipersonal");

        Ambiente aula = new Ambiente();
        aula.setNombreAmbiente("Aula 101");

        DetalleActivoIncorporacion d1 = new DetalleActivoIncorporacion();
        d1.setNombreBien("Pupitre Unipersonal");
        d1.setDescripcionCaracteristicas("Madera y metal");
        d1.setCatalogoBien(cat);
        d1.setAmbiente(aula);
        d1.setEstadoFisico(1);
        d1.setCostoAdquisicion(java.math.BigDecimal.valueOf(350));

        DetalleActivoIncorporacion d2 = new DetalleActivoIncorporacion();
        d2.setNombreBien("Pupitre Unipersonal");
        d2.setDescripcionCaracteristicas("Madera y metal");
        d2.setCatalogoBien(cat);
        d2.setAmbiente(aula);
        d2.setEstadoFisico(1);
        d2.setCostoAdquisicion(java.math.BigDecimal.valueOf(350));

        ActivoFijo a1 = new ActivoFijo();
        a1.setCodigoPatrimonial("100000000000101");
        a1.setCatalogoBien(cat);
        a1.setAmbiente(aula);
        a1.setEstadoFisico(1);

        ActivoFijo a2 = new ActivoFijo();
        a2.setCodigoPatrimonial("100000000000102");
        a2.setCatalogoBien(cat);
        a2.setAmbiente(aula);
        a2.setEstadoFisico(1);

        byte[] pdf = generadorPdfService.generarPdfActaIncorporacion(sol, List.of(d1, d2), List.of(a1, a2), dir, ubm);
        assertNotNull(pdf);

        try (PdfReader reader = new PdfReader(pdf)) {
            assertEquals(1, reader.getNumberOfPages());
            assertEquals(2, contarImagenesEnPagina(reader, 1), "Debe incrustar ambos logos GAMLP");
            assertPaginacionExacta(reader, 1, 1);

            String texto = new PdfTextExtractor(reader).getTextFromPage(1).replaceAll("\\s+", " ");
            assertTrue(texto.contains("FORMULARIO I — ACTA DE INCORPORACIÓN DE BIENES DE USO"));
            assertTrue(texto.contains("ACTA-INC-2026-00012"));
            assertTrue(texto.contains("Donación Externa / ONG"));
            assertTrue(texto.contains("TOTAL BIENES INCORPORADOS: 2"));
            assertTrue(texto.contains("100000000000101") && texto.contains("100000000000102"));
            assertTrue(texto.contains("Art. 148°") && texto.contains("D.S. 181") && texto.contains("Ley N° 1178"));
            assertTrue(texto.contains("ADVERTENCIA DE DEVOLUCIÓN OBLIGATORIA POR CESACIÓN O TRASLADO"));
        }
    }

    @Test
    void testGenerarPdfActaTransferenciaEntreUe_ClausulasNormativasYFirmaUbm_YTipoMovimiento9() throws Exception {
        UnidadEducativa ueOrig = new UnidadEducativa();
        ueOrig.setNombreColegio("U.E. Copacabana");
        UnidadEducativa ueDest = new UnidadEducativa();
        ueDest.setNombreColegio("U.E. Bolívar");
        Ambiente ambDest = new Ambiente();
        ambDest.setNombreAmbiente("Aula 3ro B");

        Usuario dirOrig = new Usuario();
        dirOrig.setNombres("Víctor");
        dirOrig.setApellidos("Morales");
        dirOrig.setCarnetIdentidad("4001001");
        Usuario dirDest = new Usuario();
        dirDest.setNombres("Carlos");
        dirDest.setApellidos("Quispe");
        dirDest.setCarnetIdentidad("7002002");
        Usuario ubm = new Usuario();
        ubm.setNombres("Elena");
        ubm.setApellidos("Paredes");
        ubm.setCarnetIdentidad("1009001");

        TransferenciaCustodia trf = new TransferenciaCustodia();
        trf.setCodigoActa("TRF-2026-0042");
        trf.setUeOrigen(ueOrig);
        trf.setUeDestino(ueDest);
        trf.setAmbienteDestino(ambDest);
        trf.setDirectorOrigen(dirOrig);
        trf.setDirectorDestino(dirDest);
        trf.setUsuarioUbm(ubm);
        trf.setMotivo("Redistribución oficial");
        trf.setTotalActivos(1);
        trf.setFechaCreacion(LocalDateTime.of(2026, 11, 27, 10, 0));

        CatalogoBien cat = new CatalogoBien();
        cat.setNombreBien("Pupitre Metálico");
        ActivoFijo act = new ActivoFijo();
        act.setCodigoPatrimonial("100000000000042");
        act.setCatalogoBien(cat);
        act.setEstadoFisico(1);

        byte[] pdfTrf = generadorPdfService.generarPdfActaTransferenciaEntreUe(trf, List.of(act));
        try (PdfReader reader = new PdfReader(pdfTrf)) {
            assertEquals(2, contarImagenesEnPagina(reader, 1));
            assertPaginacionExacta(reader, 1, reader.getNumberOfPages());
            String texto = new PdfTextExtractor(reader).getTextFromPage(1).replaceAll("\\s+", " ");
            assertTrue(texto.contains("Art. 148°") && texto.contains("D.S. 181") && texto.contains("Ley N° 1178"));
            assertTrue(texto.contains("devolución obligatoria"));
            assertTrue(texto.contains("AUTORIZACIÓN UBM"));
            assertTrue(texto.contains("Elena Paredes"));
        }

        // Verificar formatearTipoMovimiento(9) y cláusula normativa en generarPdfActaMovimiento
        HistorialMovimiento mov9 = new HistorialMovimiento();
        mov9.setIdMovimiento(909);
        mov9.setTipoMovimiento(9);
        mov9.setEstadoMovimiento(4);
        mov9.setCodigoVerificacionUuid("uuid-trf-909");
        mov9.setFechaHoraMovimiento(LocalDateTime.of(2026, 11, 27, 10, 5));
        mov9.setActivoFijo(act);
        mov9.setAmbienteDestino(ambDest);

        byte[] pdfMov9 = generadorPdfService.generarPdfActaMovimiento(mov9);
        try (PdfReader reader = new PdfReader(pdfMov9)) {
            String texto = new PdfTextExtractor(reader).getTextFromPage(1).replaceAll("\\s+", " ");
            assertTrue(texto.contains("Transferencia entre Unidades Educativas"));
            assertTrue(texto.contains("Art. 148°") && texto.contains("D.S. 181") && texto.contains("Ley N° 1178"));
        }
    }

    @Test
    void testGenerarPdfActaBajaDefinitivaYInformeBajasDeterioro_LogosPaginacionYNormativaRA002_2008() throws Exception {
        Subalcaldia sub = new Subalcaldia();
        sub.setNombreSubalcaldia("Subalcaldía Centro");
        DistritoMunicipal dm = new DistritoMunicipal();
        dm.setSubalcaldia(sub);
        SieInfraestructura infra = new SieInfraestructura();
        infra.setCodigoSieInfraestructura("80730001");
        infra.setNombreEdificio("Módulo Educativo Central");
        infra.setDistritoMunicipal(dm);

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(10);
        ue.setNombreColegio("U.E. Copacabana");
        ue.setCodigoSieAcademico("80730001");
        ue.setSieInfraestructura(infra);

        Ambiente aula = new Ambiente();
        aula.setNombreAmbiente("Aula 2do A");
        aula.setUnidadEducativa(ue);

        CatalogoBien cat = new CatalogoBien();
        cat.setCodigoClasificador("43110");
        cat.setNombreBien("Pupitre Escolar Metálico");

        ActivoFijo act = new ActivoFijo();
        act.setIdActivo(501);
        act.setCodigoPatrimonial("100000000000501");
        act.setCatalogoBien(cat);
        act.setAmbiente(aula);
        act.setEstadoFisico(4);
        act.setEsOperativo(false);
        act.setMarcaBaja(true);
        act.setEstadoLegal(4);

        Usuario dir = new Usuario();
        dir.setIdUsuario(4);
        dir.setNombres("Víctor Hugo");
        dir.setApellidos("Morales Mamani");
        dir.setCarnetIdentidad("4892110 LP");

        Usuario ubm = new Usuario();
        ubm.setIdUsuario(1);
        ubm.setNombres("Elena");
        ubm.setApellidos("Paredes Quispe");
        ubm.setCarnetIdentidad("1009001 LP");

        HistorialMovimiento movBaja = new HistorialMovimiento();
        movBaja.setIdMovimiento(701);
        movBaja.setTipoMovimiento(6);
        movBaja.setEstadoMovimiento(4);
        movBaja.setActivoFijo(act);
        movBaja.setAmbienteOrigen(aula);
        movBaja.setNroResolucionRespaldo("RES-UBM-BAJA-2026-0701");
        movBaja.setObservaciones("Deterioro estructural severo e irreparable.");
        movBaja.setDictamenUbm("Se aprueba la baja definitiva del activo tras verificación técnica.");
        movBaja.setTipoBaja(1);
        movBaja.setFechaHoraMovimiento(LocalDateTime.of(2026, 11, 20, 10, 0));
        movBaja.setFechaAutorizacion(LocalDateTime.of(2026, 11, 27, 15, 30));

        // 1. Acta / Resolución Oficial de Baja Definitiva
        byte[] pdfActa = generadorPdfService.generarPdfActaBajaDefinitiva(movBaja, dir, ubm);
        assertNotNull(pdfActa);
        try (PdfReader reader = new PdfReader(pdfActa)) {
            assertEquals(1, reader.getNumberOfPages());
            assertEquals(2, contarImagenesEnPagina(reader, 1), "Debe incrustar ambos logos GAMLP");
            assertPaginacionExacta(reader, 1, 1);

            String texto = new PdfTextExtractor(reader).getTextFromPage(1).replaceAll("\\s+", " ");
            assertTrue(texto.contains("ACTA Y RESOLUCIÓN OFICIAL DE BAJA DEFINITIVA DE BIEN MUEBLE ESCOLAR"));
            assertTrue(texto.contains("RES-UBM-BAJA-2026-0701"));
            assertTrue(texto.contains("100000000000501"));
            assertTrue(texto.contains("Decreto Supremo N° 0181") && texto.contains("NB-SABS"));
            assertTrue(texto.contains("Ley N° 1178"));
            assertTrue(texto.contains("Resolución Administrativa N° 002/2008 D.A.G."));
            assertTrue(texto.contains("Víctor Hugo Morales Mamani"));
            assertTrue(texto.contains("Elena Paredes Quispe"));
        }

        // 2. Informe Consolidado de Bajas y Deterioro (logos, UBM y R.A. 002/2008 D.A.G.)
        byte[] pdfInforme = generadorPdfService.generarPdfInformeBajasDeterioro(ue, List.of(act));
        assertNotNull(pdfInforme);
        try (PdfReader reader = new PdfReader(pdfInforme)) {
            assertEquals(2, contarImagenesEnPagina(reader, 1));
            assertPaginacionExacta(reader, 1, reader.getNumberOfPages());

            String texto = new PdfTextExtractor(reader).getTextFromPage(1).replaceAll("\\s+", " ");
            assertTrue(texto.contains("UNIDAD DE BIENES MUEBLES (UBM)"));
            assertTrue(texto.contains("D.S. 181") && texto.contains("Ley N° 1178"));
            assertTrue(texto.contains("002/2008 D.A.G."));
        }
    }

    @Test
    void testGenerarPdfActaRelevo_LogosGamlpPaginacionNormativaY3Firmas() throws Exception {
        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(1);
        ue.setNombreColegio("U.E. Copacabana");
        ue.setCodigoSieAcademico("80730001");
        ue.setTurno(1);

        Usuario saliente = new Usuario();
        saliente.setIdUsuario(4);
        saliente.setNombres("Víctor Hugo");
        saliente.setApellidos("Morales Mamani");
        saliente.setCarnetIdentidad("4000004 LP");

        Usuario entrante = new Usuario();
        entrante.setIdUsuario(7);
        entrante.setNombres("Rolando");
        entrante.setApellidos("Mendoza Tapia");
        entrante.setCarnetIdentidad("7000007 LP");

        Ambiente aula = new Ambiente();
        aula.setNombreAmbiente("Aula 1ro Primaria");

        CatalogoBien cat = new CatalogoBien();
        cat.setNombreBien("Pupitre Bipersonal");

        List<ActivoFijo> activos = new ArrayList<>();
        for (int i = 1; i <= 35; i++) {
            ActivoFijo a = new ActivoFijo();
            a.setIdActivo(i);
            a.setCodigoPatrimonial(String.format("10000000000%04d", i));
            a.setCatalogoBien(cat);
            a.setAmbiente(aula);
            a.setEstadoFisico(i == 1 ? 3 : 1);
            a.setEsOperativo(i != 1);
            activos.add(a);
        }

        HistorialMovimiento cabecera = new HistorialMovimiento();
        cabecera.setIdMovimiento(500);
        cabecera.setCodigoVerificacionUuid("UUID-REL-M12-001");
        cabecera.setFechaHoraMovimiento(LocalDateTime.of(2026, 11, 27, 10, 0));

        byte[] pdf = generadorPdfService.generarPdfActaRelevo(
                cabecera, ue, saliente, entrante, activos, java.util.Set.of(1));
        assertNotNull(pdf);

        try (PdfReader reader = new PdfReader(pdf)) {
            int totalPaginas = reader.getNumberOfPages();
            assertTrue(totalPaginas >= 2, "Un acta de relevo con 35 activos debe ocupar al menos 2 páginas");
            assertEquals(2, contarImagenesEnPagina(reader, 1), "Debe incrustar ambos logos oficiales GAMLP");

            StringBuilder sb = new StringBuilder();
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            for (int p = 1; p <= totalPaginas; p++) {
                assertPaginacionExacta(reader, p, totalPaginas);
                sb.append(extractor.getTextFromPage(p)).append(" ");
            }
            String texto = sb.toString().replaceAll("\\s+", " ");
            assertTrue(texto.contains("UNIDAD DE BIENES MUEBLES (UBM)"));
            assertTrue(texto.contains("80730001"), "Debe incluir el Código SIE Académico");
            assertTrue(texto.contains("Art. 148°") && texto.contains("Decreto Supremo N° 0181"));
            assertTrue(texto.contains("Ley N° 1178"));
            assertTrue(texto.contains("DEVOLUCIÓN OBLIGATORIA POR CESACIÓN O TRASLADO"));
            assertTrue(!texto.contains("Prof. "), "No debe anteponer el prefijo fijo 'Prof. ' a los directores");
            assertTrue(texto.contains("DIRECTOR(A) SALIENTE (ENTREGÓ)"));
            assertTrue(texto.contains("DIRECTOR(A) ENTRANTE (RECIBIÓ)"));
            assertTrue(texto.contains("HOMOLOGACIÓN Y V°B° UBM"));
            assertTrue(texto.contains("Firma y Sello Oficial"));
            assertTrue(texto.contains("ACTA-REL-2026-00500"), "Debe incluir correlativo anual de 5 dígitos ACTA-REL-2026-00500");
        }
    }

    @Test
    void testGenerarPdfDeclaracionJuradaAnual_LogosPaginacionUbmTurnoContinuoNormativaYFirmas() throws Exception {
        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setCodigoSieInfraestructura("80730001");
        infra.setNombreEdificio("Módulo Educativo Central");

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(10);
        ue.setNombreColegio("U.E. República de Cuba");
        ue.setCodigoSieAcademico("80731010");
        ue.setTurno(4); // Turno Continuo
        ue.setSieInfraestructura(infra);

        Usuario director = new Usuario();
        director.setIdUsuario(4);
        director.setNombres("Elena");
        director.setApellidos("Paredes Mamani");
        director.setCarnetIdentidad("6123456 LP");

        Ambiente aula = new Ambiente();
        aula.setNombreAmbiente("Aula 2do Secundaria");
        aula.setTipoUso(1);

        CatalogoBien cat = new CatalogoBien();
        cat.setNombreBien("Mesa Escolar Metálica");

        List<ActivoFijo> activos = new ArrayList<>();
        for (int i = 1; i <= 40; i++) {
            ActivoFijo a = new ActivoFijo();
            a.setIdActivo(i);
            a.setCodigoPatrimonial(String.format("10000000002%04d", i));
            a.setCatalogoBien(cat);
            a.setAmbiente(aula);
            a.setEstadoFisico(1);
            a.setEsOperativo(true);
            activos.add(a);
        }

        DeclaracionJurada dec = new DeclaracionJurada();
        dec.setIdDeclaracion(99);
        dec.setGestion(2026);
        dec.setTipoAlcance(3);
        dec.setCodigoVerificacionUuid("UUID-CIERRE-M14-99");
        dec.setTotalActivosValidados(40);
        dec.setTotalOperativos(40);
        dec.setTotalNoOperativos(0);
        dec.setTotalBajas(0);
        dec.setFechaFirmaDigital(LocalDateTime.of(2026, 11, 27, 11, 0));

        byte[] pdf = generadorPdfService.generarPdfDeclaracionJuradaAnual(dec, ue, director, activos);
        assertNotNull(pdf);

        try (PdfReader reader = new PdfReader(pdf)) {
            int totalPaginas = reader.getNumberOfPages();
            assertTrue(totalPaginas >= 2, "Una declaración anual con 40 activos debe ocupar al menos 2 páginas");
            assertEquals(2, contarImagenesEnPagina(reader, 1), "Debe incrustar ambos logos oficiales GAMLP");

            StringBuilder sb = new StringBuilder();
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            for (int p = 1; p <= totalPaginas; p++) {
                assertPaginacionExacta(reader, p, totalPaginas);
                sb.append(extractor.getTextFromPage(p)).append(" ");
            }
            String texto = sb.toString().replaceAll("\\s+", " ");
            assertTrue(texto.contains("UNIDAD DE BIENES MUEBLES (UBM) — DIRECCIÓN DE ADMINISTRACIÓN GENERAL"));
            assertTrue(texto.contains("Continuo"), "Debe formatear el turno 4 como Continuo");
            assertTrue(texto.contains("Art. 148°") && texto.contains("0181") && texto.contains("1178"));
            assertTrue(texto.contains("DEVOLUCIÓN OBLIGATORIA"));
            assertTrue(texto.contains("Elena Paredes Mamani") && texto.contains("6123456 LP"));
            assertTrue(texto.contains("DIRECTOR / FUNCIONARIO CUSTODIO"), "Debe contener bloque de firma del Director");
            assertTrue(texto.contains("RECEPCIÓN Y CONFORMIDAD — UNIDAD DE BIENES MUEBLES (UBM / GAMLP)"), "Debe contener bloque de contrafirma UBM");
        }
    }

    @Test
    void testFormularioIDotacion_Correlativo5DigitosYMargenDerechoSinError() throws Exception {
        Subalcaldia sub = new Subalcaldia();
        sub.setNombreSubalcaldia("Subalcaldía Max Paredes");
        DistritoMunicipal dm = new DistritoMunicipal();
        dm.setSubalcaldia(sub);
        SieInfraestructura infra = new SieInfraestructura();
        infra.setCodigoSieInfraestructura("80730099");
        infra.setNombreEdificio("Unidad Educativa Complejo Educativo La Paz Bicentenario");
        infra.setDistritoMunicipal(dm);

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(9);
        ue.setNombreColegio("U.E. República de Alemania - Turno Mañana");
        ue.setCodigoSieAcademico("80730099");
        ue.setSieInfraestructura(infra);

        Usuario director = new Usuario();
        director.setIdUsuario(14);
        director.setCarnetIdentidad("7011223 LP");
        director.setNombres("María Fernanda");
        director.setApellidos("Choquehuanca Quispe");

        Usuario operadorUbm = new Usuario();
        operadorUbm.setIdUsuario(1);
        operadorUbm.setNombres("Elena");
        operadorUbm.setApellidos("Quispe Vargas");

        SolicitudDotacion dot = new SolicitudDotacion();
        dot.setIdSolicitudDotacion(915);
        dot.setUnidadEducativa(ue);
        dot.setNumeroActaAsignacion("ACTA-DOT-2026-00015");
        dot.setFechaDictamen(LocalDateTime.of(2026, 11, 27, 15, 0));
        dot.setDescripcionPedido("Dotación institucional de equipamiento pedagógico completo para aulas de secundaria");

        CatalogoBien cat = new CatalogoBien();
        cat.setCodigoClasificador("43110");
        cat.setNombreBien("Pupitre Bipersonal Reforzado con Estructura Metálica");
        cat.setDescripcion("Tablero melamínico de alta resistencia");

        Ambiente aula = new Ambiente();
        aula.setNombreAmbiente("Laboratorio Multidisciplinario de Ciencias Exactas - Bloque B");

        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(1);
        activo.setCodigoPatrimonial("100000000000015");
        activo.setCatalogoBien(cat);
        activo.setAmbiente(aula);
        activo.setEstadoFisico(1);

        byte[] pdf = generadorPdfService.generarPdfActaDotacion(dot, List.of(activo), director, operadorUbm,
                aula.getNombreAmbiente());

        assertNotNull(pdf);
        assertTrue(pdf.length > 500);
        assertTrue(new String(pdf, 0, 5, StandardCharsets.US_ASCII).startsWith("%PDF-"));

        try (PdfReader reader = new PdfReader(pdf)) {
            assertEquals(1, reader.getNumberOfPages());
            String texto = new PdfTextExtractor(reader).getTextFromPage(1);
            assertTrue(texto.contains("ACTA-DOT-2026-00015"),
                    "Debe imprimir el correlativo anual de 5 dígitos en el encabezado del Formulario I");
            assertTrue(texto.contains("Art. 148°") && texto.contains("D.S. 181") && texto.contains("Ley N° 1178"));
            assertTrue(texto.contains("DEVOLUCIÓN OBLIGATORIA"));
        }
    }

    @Test
    void testGenerarPdfActaBajaDefinitiva_ConCorrelativoAnualYAmbosBloquesFirma() throws Exception {
        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(10);
        ue.setCodigoSieAcademico("80730010");
        ue.setNombreColegio("U.E. Copacabana Mañana");

        Ambiente aula = new Ambiente();
        aula.setNombreAmbiente("Aula 101");
        aula.setUnidadEducativa(ue);

        CatalogoBien cat = new CatalogoBien();
        cat.setNombreBien("Pupitre Metálico Escolar");
        cat.setDescripcion("Estructura metálica con tablero");

        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(501);
        activo.setCodigoPatrimonial("100000000000501");
        activo.setCatalogoBien(cat);
        activo.setAmbiente(aula);

        Usuario director = new Usuario();
        director.setNombres("Carlos");
        director.setApellidos("Mendoza");
        director.setCarnetIdentidad("6543210 LP");
        director.setUnidadEducativa(ue);

        Usuario ubm = new Usuario();
        ubm.setNombres("Elena");
        ubm.setApellidos("Quispe");
        ubm.setCarnetIdentidad("1234567 LP");

        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setIdMovimiento(122);
        mov.setActivoFijo(activo);
        mov.setAmbienteOrigen(aula);
        mov.setTipoBaja(1);
        mov.setNroResolucionRespaldo("ACTA-BAJ-2026-00001 | RES-UBM-2026-001");
        mov.setCodigoVerificacionUuid("uuid-baja-acta-00001");
        mov.setDictamenUbm("Daño estructural irreparable verificado in situ.");
        mov.setObservaciones("Expediente respaldado con informe técnico.");
        mov.setFechaAutorizacion(LocalDateTime.of(2026, 11, 28, 10, 30));

        byte[] pdf = generadorPdfService.generarPdfActaBajaDefinitiva(mov, director, ubm);

        assertNotNull(pdf);
        assertTrue(pdf.length > 500);
        try (PdfReader reader = new PdfReader(pdf)) {
            String texto = new PdfTextExtractor(reader).getTextFromPage(1);
            assertTrue(texto.contains("ACTA-BAJ-2026-00001"), "Debe incluir el correlativo anual ACTA-BAJ-2026-00001");
            assertTrue(texto.contains("DIRECTOR / FUNCIONARIO CUSTODIO"), "Debe incluir bloque de firma izquierdo Director");
            assertTrue(texto.contains("ADMINISTRADOR / TÉCNICO UBM"), "Debe incluir bloque de firma derecho UBM");
        }
    }
}
