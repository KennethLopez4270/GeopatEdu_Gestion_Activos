package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DeclaracionJurada;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DetalleDeclaracionActivo;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeneradorPdfServiceTest {

    private GeneradorPdfService generadorPdfService;

    @BeforeEach
    void setUp() {
        generadorPdfService = new GeneradorPdfServiceImpl();
    }

    @Test
    void testGenerarPdfDeclaracionJurada() {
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
        activo.setEstadoFisico(701);
        activo.setEsOperativo(true);

        DeclaracionJurada declaracion = new DeclaracionJurada();
        declaracion.setIdDeclaracion(1);
        declaracion.setCodigoVerificacionUuid("e0a12f45-6789-4bcd-8ef0-1234567890ab");
        declaracion.setTipoActa(1001);
        declaracion.setUsuarioDirector(4);
        declaracion.setSieInfraestructura(infra);
        declaracion.setTotalActivosValidados(1);
        declaracion.setFechaFirmaDigital(LocalDateTime.now());
        declaracion.setEstaSellado(false);

        DetalleDeclaracionActivo det = new DetalleDeclaracionActivo();
        det.setIdDetalleDeclaracion(100);
        det.setDeclaracionJurada(declaracion);
        det.setActivoFijo(activo);
        det.setEstadoFisicoAlFirmar(701);
        det.setEsOperativoAlFirmar(true);

        byte[] pdf = generadorPdfService.generarPdfDeclaracionJurada(declaracion, List.of(det));

        assertNotNull(pdf);
        assertTrue(pdf.length > 500, "El PDF generado debe contener contenido binario real");
        String header = new String(pdf, 0, 4, StandardCharsets.US_ASCII);
        assertTrue(header.startsWith("%PDF"), "El archivo debe iniciar con la cabecera estándar %PDF");
    }

    @Test
    void testGenerarPdfActaMovimiento() {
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
    }
}

