package bo.gob.lapaz.geopatedu.inventario.repository;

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
import bo.gob.lapaz.geopatedu.trazabilidad.service.DeclaracionJuradaServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ActivoFijoRepositoryJpaTest {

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
    private DeclaracionJuradaServiceImpl declaracionJuradaService;

    @Test
    @DisplayName("contarActivosCustodioEnUe: cuenta activos en aula compartida (id_ue IS NULL) sin perder filas por INNER JOIN implícito")
    void testContarActivosCustodioEnUe_AulaCompartidaIdUeNull_CuentaSoloActivosDelDirectorEnEseEdificio() {
        Subalcaldia sub = new Subalcaldia();
        sub.setNombreSubalcaldia("Macrodistrito Prueba JPQL");
        sub = subalcaldiaRepository.save(sub);

        DistritoMunicipal dm = new DistritoMunicipal();
        dm.setNumeroDistrito(99);
        dm.setSubalcaldia(sub);
        dm = distritoMunicipalRepository.save(dm);

        String poligono = "POLYGON((-68.13 -16.50, -68.12 -16.50, -68.12 -16.49, -68.13 -16.49, -68.13 -16.50))";
        LocalDateTime ahora = LocalDateTime.now();

        SieInfraestructura sieA = new SieInfraestructura();
        sieA.setCodigoSieInfraestructura("9990001");
        sieA.setNombreEdificio("Edificio Prueba A");
        sieA.setAreaPoligonoGps(poligono);
        sieA.setDistritoMunicipal(dm);
        sieA.setUsuarioCreacion(1);
        sieA.setFechaCreacion(ahora);
        sieA.setMarcaBaja(false);
        sieA = sieInfraestructuraRepository.save(sieA);

        SieInfraestructura sieB = new SieInfraestructura();
        sieB.setCodigoSieInfraestructura("9990002");
        sieB.setNombreEdificio("Edificio Prueba B");
        sieB.setAreaPoligonoGps(poligono);
        sieB.setDistritoMunicipal(dm);
        sieB.setUsuarioCreacion(1);
        sieB.setFechaCreacion(ahora);
        sieB.setMarcaBaja(false);
        sieB = sieInfraestructuraRepository.save(sieB);

        UnidadEducativa ueManana = new UnidadEducativa();
        ueManana.setCodigoSieAcademico("99900011");
        ueManana.setNombreColegio("Mañana Prueba A");
        ueManana.setTurno(1);
        ueManana.setNivelEducativo(2);
        ueManana.setCantidadEstudiantes(200);
        ueManana.setSieInfraestructura(sieA);
        ueManana.setUsuarioDirectorTitularActual(9001);
        ueManana.setUsuarioCreacion(1);
        ueManana.setFechaCreacion(ahora);
        ueManana.setMarcaBaja(false);
        ueManana = unidadEducativaRepository.save(ueManana);

        UnidadEducativa ueTarde = new UnidadEducativa();
        ueTarde.setCodigoSieAcademico("99900012");
        ueTarde.setNombreColegio("Tarde Prueba A");
        ueTarde.setTurno(2);
        ueTarde.setNivelEducativo(2);
        ueTarde.setCantidadEstudiantes(180);
        ueTarde.setSieInfraestructura(sieA);
        ueTarde.setUsuarioDirectorTitularActual(9002);
        ueTarde.setUsuarioCreacion(1);
        ueTarde.setFechaCreacion(ahora);
        ueTarde.setMarcaBaja(false);
        ueTarde = unidadEducativaRepository.save(ueTarde);

        UnidadEducativa ueOtroEdificio = new UnidadEducativa();
        ueOtroEdificio.setCodigoSieAcademico("99900021");
        ueOtroEdificio.setNombreColegio("Mañana Prueba B");
        ueOtroEdificio.setTurno(1);
        ueOtroEdificio.setNivelEducativo(2);
        ueOtroEdificio.setCantidadEstudiantes(150);
        ueOtroEdificio.setSieInfraestructura(sieB);
        ueOtroEdificio.setUsuarioDirectorTitularActual(9003);
        ueOtroEdificio.setUsuarioCreacion(1);
        ueOtroEdificio.setFechaCreacion(ahora);
        ueOtroEdificio.setMarcaBaja(false);
        ueOtroEdificio = unidadEducativaRepository.save(ueOtroEdificio);

        // Aula 101 compartida (tipoUso = 2, unidadEducativa = null)
        Ambiente aula101Compartida = new Ambiente();
        aula101Compartida.setNombreAmbiente("Aula 101");
        aula101Compartida.setTipoUso(2);
        aula101Compartida.setCategoriaEspacio(1);
        aula101Compartida.setNivelEscolar(2);
        aula101Compartida.setCapacidadAlumnos(35);
        aula101Compartida.setSieInfraestructura(sieA);
        aula101Compartida.setUnidadEducativa(null);
        aula101Compartida.setUsuarioCreacion(1);
        aula101Compartida.setFechaCreacion(ahora);
        aula101Compartida.setMarcaBaja(false);
        aula101Compartida = ambienteRepository.save(aula101Compartida);

        // Ambiente exclusivo de Mañana Prueba A
        Ambiente dirMananaAmb = new Ambiente();
        dirMananaAmb.setNombreAmbiente("Dirección Mañana");
        dirMananaAmb.setTipoUso(1);
        dirMananaAmb.setCategoriaEspacio(2);
        dirMananaAmb.setNivelEscolar(2);
        dirMananaAmb.setCapacidadAlumnos(0);
        dirMananaAmb.setSieInfraestructura(sieA);
        dirMananaAmb.setUnidadEducativa(ueManana);
        dirMananaAmb.setUsuarioCreacion(1);
        dirMananaAmb.setFechaCreacion(ahora);
        dirMananaAmb.setMarcaBaja(false);
        dirMananaAmb = ambienteRepository.save(dirMananaAmb);

        CatalogoBien cat = new CatalogoBien();
        cat.setCodigoClasificador("99901");
        cat.setNombreBien("Pupitre Test JPQL");
        cat.setCategoria(1);
        cat.setDescripcion("Pupitre de prueba para test JPA de aulas compartidas");
        cat.setUsuarioCreacion(1);
        cat.setFechaCreacion(ahora);
        cat.setMarcaBaja(false);
        cat = catalogoBienRepository.save(cat);

        // 3 activos en Aula 101 compartida para Director Mañana (9001) + 1 exclusivo = 4
        for (int i = 1; i <= 3; i++) {
            activoFijoRepository.save(crearActivo("99900000000000" + i, cat, aula101Compartida, 9001));
        }
        activoFijoRepository.save(crearActivo("999000000000004", cat, dirMananaAmb, 9001));

        // 2 activos en Aula 101 compartida para Director Tarde (9002)
        activoFijoRepository.save(crearActivo("999000000000005", cat, aula101Compartida, 9002));
        activoFijoRepository.save(crearActivo("999000000000006", cat, aula101Compartida, 9002));

        activoFijoRepository.flush();

        // Director Mañana debe contar sus 3 bienes en Aula 101 compartida + 1 exclusivo = 4
        assertEquals(4L, activoFijoRepository.contarActivosCustodioEnUe(9001, ueManana.getIdUe()),
                "Debe contar los 3 activos en Aula 101 compartida (id_ue IS NULL) más 1 exclusivo");

        // Director Tarde debe contar exactamente sus 2 bienes en Aula 101 compartida (sin ver los de Mañana)
        assertEquals(2L, activoFijoRepository.contarActivosCustodioEnUe(9002, ueTarde.getIdUe()),
                "Debe contar los 2 activos de Turno Tarde en Aula 101 compartida");

        // Otro edificio debe devolver 0 para Director Mañana
        assertEquals(0L, activoFijoRepository.contarActivosCustodioEnUe(9001, ueOtroEdificio.getIdUe()),
                "No debe contar activos de otro edificio");

        // findActivosPorUeOCustodio tampoco debe descartar los bienes en Aula 101 compartida
        List<ActivoFijo> activosTarde = activoFijoRepository.findActivosPorUeOCustodio(ueTarde.getIdUe(), 9002);
        assertEquals(2, activosTarde.size(),
                "findActivosPorUeOCustodio debe incluir los 2 activos en Aula 101 compartida (id_ue IS NULL)");
    }

    @Test
    @DisplayName("Declaración Jurada Anual (H2 real): partición estricta por usuario_custodio en Mañana (ue_responsable) y Tarde (concurrente)")
    void testDeclaracionJuradaParticionPorCustodio_H2Real() {
        LocalDateTime ahora = LocalDateTime.now();

        Subalcaldia sub = new Subalcaldia();
        sub.setNombreSubalcaldia("Macrodistrito Prueba DJ");
        sub = subalcaldiaRepository.save(sub);

        DistritoMunicipal dm = new DistritoMunicipal();
        dm.setNumeroDistrito(98);
        dm.setSubalcaldia(sub);
        dm = distritoMunicipalRepository.save(dm);

        String poligono = "POLYGON((-68.13 -16.50, -68.12 -16.50, -68.12 -16.49, -68.13 -16.49, -68.13 -16.50))";

        SieInfraestructura sie = new SieInfraestructura();
        sie.setCodigoSieInfraestructura("9980001");
        sie.setNombreEdificio("Edificio Prueba DJ");
        sie.setAreaPoligonoGps(poligono);
        sie.setDistritoMunicipal(dm);
        sie.setUsuarioCreacion(1);
        sie.setFechaCreacion(ahora);
        sie.setMarcaBaja(false);
        sie = sieInfraestructuraRepository.save(sie);

        UnidadEducativa ueManana = new UnidadEducativa();
        ueManana.setCodigoSieAcademico("99800011");
        ueManana.setNombreColegio("Mañana Prueba A");
        ueManana.setTurno(1);
        ueManana.setNivelEducativo(2);
        ueManana.setCantidadEstudiantes(200);
        ueManana.setSieInfraestructura(sie);
        ueManana.setUsuarioDirectorTitularActual(9001);
        ueManana.setUsuarioCreacion(1);
        ueManana.setFechaCreacion(ahora);
        ueManana.setMarcaBaja(false);
        ueManana = unidadEducativaRepository.save(ueManana);

        UnidadEducativa ueTarde = new UnidadEducativa();
        ueTarde.setCodigoSieAcademico("99800012");
        ueTarde.setNombreColegio("Tarde Prueba A");
        ueTarde.setTurno(2);
        ueTarde.setNivelEducativo(2);
        ueTarde.setCantidadEstudiantes(180);
        ueTarde.setSieInfraestructura(sie);
        ueTarde.setUsuarioDirectorTitularActual(9002);
        ueTarde.setUsuarioCreacion(1);
        ueTarde.setFechaCreacion(ahora);
        ueTarde.setMarcaBaja(false);
        ueTarde = unidadEducativaRepository.save(ueTarde);

        sie.setUeResponsable(ueManana);
        sie = sieInfraestructuraRepository.save(sie);

        // Aula 101 compartida (tipo_uso = 2, id_ue = NULL)
        Ambiente aula101 = new Ambiente();
        aula101.setNombreAmbiente("Aula 101");
        aula101.setTipoUso(2);
        aula101.setCategoriaEspacio(1);
        aula101.setNivelEscolar(2);
        aula101.setCapacidadAlumnos(35);
        aula101.setSieInfraestructura(sie);
        aula101.setUnidadEducativa(null);
        aula101.setUsuarioCreacion(1);
        aula101.setFechaCreacion(ahora);
        aula101.setMarcaBaja(false);
        aula101 = ambienteRepository.save(aula101);

        // Dirección Mañana exclusiva (tipo_uso = 1, id_ue = Mañana)
        Ambiente dirManana = new Ambiente();
        dirManana.setNombreAmbiente("Dirección Mañana");
        dirManana.setTipoUso(1);
        dirManana.setCategoriaEspacio(2);
        dirManana.setNivelEscolar(2);
        dirManana.setCapacidadAlumnos(0);
        dirManana.setSieInfraestructura(sie);
        dirManana.setUnidadEducativa(ueManana);
        dirManana.setUsuarioCreacion(1);
        dirManana.setFechaCreacion(ahora);
        dirManana.setMarcaBaja(false);
        dirManana = ambienteRepository.save(dirManana);

        CatalogoBien cat = new CatalogoBien();
        cat.setCodigoClasificador("99801");
        cat.setNombreBien("Escritorio Test DJ");
        cat.setCategoria(1);
        cat.setDescripcion("Bien de prueba para partición de declaración jurada");
        cat.setUsuarioCreacion(1);
        cat.setFechaCreacion(ahora);
        cat.setMarcaBaja(false);
        cat = catalogoBienRepository.save(cat);

        // 2 bienes en Dirección Mañana (custodio 9001)
        activoFijoRepository.save(crearActivo("998000000000001", cat, dirManana, 9001));
        activoFijoRepository.save(crearActivo("998000000000002", cat, dirManana, 9001));

        // 3 bienes en Aula 101 compartida (custodio 9001)
        activoFijoRepository.save(crearActivo("998000000000003", cat, aula101, 9001));
        activoFijoRepository.save(crearActivo("998000000000004", cat, aula101, 9001));
        activoFijoRepository.save(crearActivo("998000000000005", cat, aula101, 9001));

        // 2 bienes en Aula 101 compartida (custodio 9002 - Turno Tarde)
        activoFijoRepository.save(crearActivo("998000000000006", cat, aula101, 9002));
        activoFijoRepository.save(crearActivo("998000000000007", cat, aula101, 9002));

        activoFijoRepository.flush();

        // Verificar partición real contra H2 via DeclaracionJuradaServiceImpl
        List<ActivoFijo> mananaAlcance1 = declaracionJuradaService.resolverActivosPorAlcanceYCustodio(
                ueManana, sie, 1, 9001, true);
        List<ActivoFijo> mananaAlcance2 = declaracionJuradaService.resolverActivosPorAlcanceYCustodio(
                ueManana, sie, 2, 9001, true);
        List<ActivoFijo> mananaAlcance3 = declaracionJuradaService.resolverActivosPorAlcanceYCustodio(
                ueManana, sie, 3, 9001, true);
        List<ActivoFijo> tardeAlcance1 = declaracionJuradaService.resolverActivosPorAlcanceYCustodio(
                ueTarde, sie, 1, 9002, false);

        assertEquals(2, mananaAlcance1.size(), "Mañana Alcance 1 debe tener exactamente 2 bienes (Dirección Mañana)");
        assertEquals(3, mananaAlcance2.size(), "Mañana Alcance 2 debe tener exactamente 3 bienes de Aula 101 (sin absorber los 2 de Tarde)");
        assertEquals(5, mananaAlcance3.size(), "Mañana Alcance 3 debe tener exactamente 5 bienes (2 exclusivos + 3 compartidos propios)");
        assertEquals(2, tardeAlcance1.size(), "Tarde Alcance 1 debe tener exactamente sus 2 bienes propios en Aula 101");
    }

    private ActivoFijo crearActivo(String codigo, CatalogoBien cat, Ambiente amb, Integer idCustodio) {
        ActivoFijo a = new ActivoFijo();
        a.setCodigoPatrimonial(codigo);
        a.setCatalogoBien(cat);
        a.setAmbiente(amb);
        a.setOrigenAdquisicion(3);
        a.setEstadoFisico(1);
        a.setEsOperativo(true);
        a.setEstadoLegal(1);
        a.setUsuarioCustodio(idCustodio);
        a.setUsuarioCreacion(1);
        a.setFechaCreacion(LocalDateTime.now());
        a.setMarcaBaja(false);
        return a;
    }
}
