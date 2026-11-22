package bo.gob.lapaz.geopatedu.common.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CatalogoSeederIdempotenciaTest {

    private JdbcTemplate jdbcTemplate;

    private static final String[][] BIENES_DONACION = {
        {"43113", "Mesa para Computadora", "1", "203", "Mesa escolar con estructura metálica y bandeja deslizable para teclado"},
        {"43114", "Armario Metálico de Dos Puertas", "1", "203", "Armario metálico con cerradura para resguardo de material pedagógico"},
        {"43115", "Vitrina / Librero Escolar", "1", "203", "Mueble de madera y vidrio para biblioteca y archivo de aula"},
        {"48111", "Computadora Portátil (Laptop)", "2", "203", "Equipo portátil para apoyo docente y prácticas estudiantiles"},
        {"48121", "Televisor Smart TV 55 Pulgadas", "2", "203", "Pantalla 4K para apoyo audiovisual en aula"},
        {"48131", "Fotocopiadora Multifuncional", "2", "203", "Equipo de copiado y escaneo de alto rendimiento para dirección y secretaría"},
        {"48141", "Sistema de Sonido / Parlante Amplificado", "2", "203", "Parlante portátil amplificado con micrófono para actos cívicos"},
        {"48150", "Router / Switch de Red Institucional", "2", "203", "Equipo de conectividad y distribución de red para laboratorio o dirección"},
        {"45130", "Kit Educativo de Robótica y Electrónica", "3", "203", "Kit didáctico con microcontroladores y sensores para formación técnica"},
        {"45140", "Instrumento Musical de Banda Escolar", "3", "203", "Instrumento de percusión o viento para banda estudiantil"},
        {"43160", "Casillero Metálico Escolar (Locker)", "4", "203", "Locker metálico de múltiples compartimentos con porta candado"},
        {"43170", "Calefactor / Estufa Eléctrica de Aula", "4", "203", "Equipo térmico de seguridad para aulas en clima frío"}
    };

    @BeforeEach
    void setupH2() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("org.h2.Driver");
        dataSource.setUrl("jdbc:h2:mem:catalogo_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL");
        dataSource.setUsername("sa");
        dataSource.setPassword("");

        jdbcTemplate = new JdbcTemplate(dataSource);

        jdbcTemplate.execute("DROP TABLE IF EXISTS catalogo_bienes");
        jdbcTemplate.execute("""
            CREATE TABLE catalogo_bienes (
                id_catalogo SERIAL PRIMARY KEY,
                codigo_clasificador VARCHAR(20) NOT NULL UNIQUE,
                nombre_bien VARCHAR(100) NOT NULL,
                categoria INT NOT NULL,
                nivel_recomendado INT,
                descripcion VARCHAR(255) NOT NULL,
                marca_baja BOOLEAN NOT NULL DEFAULT false,
                fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                usuario_creacion INT
            )
        """);

        // 13 bienes originales intactos
        String[] bienesOriginales = {
            "(1, '43110', 'Pupitre Unipersonal Metálico', 1, 203, 'Mobiliario escolar con tubo de acero', false)",
            "(2, '43111', 'Escritorio Administrativo de Dirección', 1, 203, 'Escritorio de 3 cajones', false)",
            "(3, '43120', 'Silla Escolar Ergonómica', 1, 202, 'Silla escolar apilable', false)",
            "(4, '43112', 'Mesa Bipersonal de Madera', 1, 202, 'Mesa pedagógica bipersonal', false)",
            "(5, '49110', 'Pizarra Acrílica Mural', 1, 203, 'Pizarra magnética blanca', false)",
            "(6, '48110', 'Computadora de Escritorio Core i7', 2, 203, 'Equipo de cómputo Core i7', false)",
            "(7, '48120', 'Proyector Multimedia Epson', 2, 203, 'Proyector multimedia', false)",
            "(8, '48130', 'Impresora Multifuncional Departamental', 2, 203, 'Impresora multifuncional', false)",
            "(9, '45110', 'Microscopio Binocular Óptico', 3, 203, 'Microscopio biológico profesional', false)",
            "(10, '43130', 'Estante Metálico de Archivo', 4, 203, 'Estante metálico de 5 niveles', false)",
            "(11, '48140', 'Pizarra Interactiva Táctil Smart', 2, 203, 'Pantalla interactiva 65 pulgadas', false)",
            "(12, '45120', 'Balanza de Precisión Analítica', 3, 203, 'Balanza digital de precisión', false)",
            "(13, '43150', 'Torno y Cortadora de Banco', 4, 203, 'Maquinaria de carpintería', false)"
        };

        for (String sqlVal : bienesOriginales) {
            jdbcTemplate.execute(
                "INSERT INTO catalogo_bienes (id_catalogo, codigo_clasificador, nombre_bien, categoria, nivel_recomendado, descripcion, marca_baja) VALUES " + sqlVal
            );
        }

        // Calibrar secuencia para que los siguientes inserts autonuméricos continúen después del MAX(id)
        jdbcTemplate.execute("ALTER TABLE catalogo_bienes ALTER COLUMN id_catalogo RESTART WITH 14");
    }

    private void ejecutarSeederIdempotente() {
        for (String[] bien : BIENES_DONACION) {
            Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM catalogo_bienes WHERE codigo_clasificador = ?",
                Integer.class,
                bien[0]
            );
            if (count == null || count == 0) {
                jdbcTemplate.update("""
                    INSERT INTO catalogo_bienes (codigo_clasificador, nombre_bien, categoria, nivel_recomendado, descripcion, marca_baja, fecha_creacion, usuario_creacion)
                    VALUES (?, ?, ?, ?, ?, false, CURRENT_TIMESTAMP, 1)
                """, bien[0], bien[1], Integer.parseInt(bien[2]), Integer.parseInt(bien[3]), bien[4]);
            }
        }
    }

    @Test
    @DisplayName("La carga idempotente inserta los 12 bienes de donación sin duplicar si se ejecuta dos veces ni alterar los 13 originales")
    void testCargaIdempotente_NoDuplicaNiAlteraExistentes() {
        // Conteo inicial antes de la carga de donaciones
        Integer totalInicial = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes", Integer.class);
        assertEquals(13, totalInicial, "Inicialmente debe haber exactamente 13 bienes");

        // PRIMERA EJECUCIÓN
        ejecutarSeederIdempotente();

        Integer totalDespuesPrimera = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes", Integer.class);
        assertEquals(25, totalDespuesPrimera, "Tras la primera carga deben existir exactamente 25 bienes (13 + 12)");

        // Verificar que los 13 originales siguen intactos
        Map<String, Object> pupitre = jdbcTemplate.queryForMap("SELECT * FROM catalogo_bienes WHERE id_catalogo = 1");
        assertEquals("43110", pupitre.get("codigo_clasificador"));
        assertEquals("Pupitre Unipersonal Metálico", pupitre.get("nombre_bien"));

        Map<String, Object> compu = jdbcTemplate.queryForMap("SELECT * FROM catalogo_bienes WHERE id_catalogo = 6");
        assertEquals("48110", compu.get("codigo_clasificador"));
        assertEquals("Computadora de Escritorio Core i7", compu.get("nombre_bien"));

        Map<String, Object> torno = jdbcTemplate.queryForMap("SELECT * FROM catalogo_bienes WHERE id_catalogo = 13");
        assertEquals("43150", torno.get("codigo_clasificador"));
        assertEquals("Torno y Cortadora de Banco", torno.get("nombre_bien"));

        // Verificar que los 12 nuevos se insertaron con marca_baja = false
        List<Map<String, Object>> nuevos = jdbcTemplate.queryForList("SELECT * FROM catalogo_bienes WHERE codigo_clasificador IN ('43113', '48111', '45130', '43160')");
        assertEquals(4, nuevos.size());
        for (Map<String, Object> n : nuevos) {
            assertEquals(false, n.get("marca_baja"));
            assertNotNull(n.get("nombre_bien"));
            assertNotNull(n.get("descripcion"));
        }

        // SEGUNDA EJECUCIÓN (Idempotencia estricta)
        assertDoesNotThrow(this::ejecutarSeederIdempotente, "La segunda ejecución no debe arrojar ninguna excepción ni conflicto");

        Integer totalDespuesSegunda = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes", Integer.class);
        assertEquals(25, totalDespuesSegunda, "El conteo debe permanecer exactamente en 25 tras la segunda ejecución (cero duplicados)");

        Integer codigosDistintos = jdbcTemplate.queryForObject("SELECT COUNT(DISTINCT codigo_clasificador) FROM catalogo_bienes", Integer.class);
        assertEquals(25, codigosDistintos, "Los 25 códigos clasificadores deben ser estrictamente únicos");
    }
}
