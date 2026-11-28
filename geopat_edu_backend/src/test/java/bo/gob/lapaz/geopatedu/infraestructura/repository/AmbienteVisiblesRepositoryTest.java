package bo.gob.lapaz.geopatedu.infraestructura.repository;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.DistritoMunicipal;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.Subalcaldia;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("AmbienteRepository - Consulta completa de ambientes visibles por edificio y U.E.")
class AmbienteVisiblesRepositoryTest {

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

    @Test
    @DisplayName("Retorna ambientes compartidos (tipo_uso=2 y ue IS NULL) y exclusivos de la propia UE, excluyendo exclusivos de otra UE, exclusivos huerfanos y bajas")
    void findAmbientesVisiblesPorUnidadEducativa_IncluyeCompartidosYExclusivosPropios() {
        Subalcaldia sub = new Subalcaldia();
        sub.setNombreSubalcaldia("Macrodistrito Centro Test");
        sub = subalcaldiaRepository.save(sub);

        DistritoMunicipal dist = new DistritoMunicipal();
        dist.setNumeroDistrito(99);
        dist.setSubalcaldia(sub);
        dist = distritoMunicipalRepository.save(dist);

        SieInfraestructura edificio = new SieInfraestructura();
        edificio.setCodigoSieInfraestructura("80739900");
        edificio.setNombreEdificio("Edificio Prueba Ambientes");
        edificio.setAreaPoligonoGps("POLYGON((-68.12 -16.49, -68.11 -16.49, -68.11 -16.50, -68.12 -16.50, -68.12 -16.49))");
        edificio.setDistritoMunicipal(dist);
        edificio.setMarcaBaja(false);
        edificio.setFechaCreacion(LocalDateTime.now());
        edificio.setUsuarioCreacion(1);
        edificio = sieInfraestructuraRepository.save(edificio);

        UnidadEducativa ue1 = crearUe(edificio, "U.E. Propia", "80739901");
        UnidadEducativa ue2 = crearUe(edificio, "U.E. Otra", "80739902");

        // Ambientes compartidos (tipo_uso = 2, sin UE)
        crearAmbiente(edificio, null, "Aula Compartida 101", 2, false);
        crearAmbiente(edificio, null, "Laboratorio Compartido", 2, false);
        crearAmbiente(edificio, null, "Cancha Compartida", 2, false);

        // Exclusivo huérfano (tipo_uso = 1, sin UE) -> NO debe aparecer
        crearAmbiente(edificio, null, "Ambiente Exclusivo Huerfano", 1, false);

        // Exclusivo de ue1 -> DEBE aparecer
        crearAmbiente(edificio, ue1, "Direccion Exclusiva UE1", 1, false);
        // Exclusivo de ue2 -> NO debe aparecer
        crearAmbiente(edificio, ue2, "Direccion Exclusiva UE2", 1, false);
        // Dado de baja -> NO debe aparecer
        crearAmbiente(edificio, null, "Aula Dada de Baja", 2, true);

        List<Ambiente> visibles = ambienteRepository.findAmbientesVisiblesPorUnidadEducativa(
                edificio.getIdSieInfraestructura(), ue1.getIdUe());

        List<String> nombres = visibles.stream().map(Ambiente::getNombreAmbiente).toList();

        assertEquals(4, visibles.size(), "Debe retornar 3 compartidos + 1 exclusivo de UE1");
        assertTrue(nombres.contains("Aula Compartida 101"));
        assertTrue(nombres.contains("Laboratorio Compartido"));
        assertTrue(nombres.contains("Cancha Compartida"));
        assertTrue(nombres.contains("Direccion Exclusiva UE1"));
        assertFalse(nombres.contains("Ambiente Exclusivo Huerfano"));
        assertFalse(nombres.contains("Direccion Exclusiva UE2"));
        assertFalse(nombres.contains("Aula Dada de Baja"));
    }

    private UnidadEducativa crearUe(SieInfraestructura edificio, String nombre, String sie) {
        UnidadEducativa ue = new UnidadEducativa();
        ue.setSieInfraestructura(edificio);
        ue.setNombreColegio(nombre);
        ue.setCodigoSieAcademico(sie);
        ue.setTurno(1);
        ue.setNivelEducativo(3);
        ue.setCantidadEstudiantes(100);
        ue.setMarcaBaja(false);
        ue.setFechaCreacion(LocalDateTime.now());
        ue.setUsuarioCreacion(1);
        return unidadEducativaRepository.save(ue);
    }

    private Ambiente crearAmbiente(SieInfraestructura edificio, UnidadEducativa ue, String nombre, int tipoUso, boolean baja) {
        Ambiente a = new Ambiente();
        a.setSieInfraestructura(edificio);
        a.setUnidadEducativa(ue);
        a.setNombreAmbiente(nombre);
        a.setTipoUso(tipoUso);
        a.setCategoriaEspacio(1);
        a.setNivelEscolar(3);
        a.setCapacidadAlumnos(30);
        a.setMarcaBaja(baja);
        a.setFechaCreacion(LocalDateTime.now());
        a.setUsuarioCreacion(1);
        return ambienteRepository.save(a);
    }
}
