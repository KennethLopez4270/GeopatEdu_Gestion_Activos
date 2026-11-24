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

    @BeforeEach
    void setupH2() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("org.h2.Driver");
        dataSource.setUrl("jdbc:h2:mem:catalogo_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL");
        dataSource.setUsername("sa");
        dataSource.setPassword("");

        jdbcTemplate = new JdbcTemplate(dataSource);

        // 1. Tabla conceptos con categorías base 1..4 en Grupo 6
        jdbcTemplate.execute("DROP TABLE IF EXISTS conceptos");
        jdbcTemplate.execute("""
            CREATE TABLE conceptos (
                concepto_id SERIAL PRIMARY KEY,
                grupo_id INT NOT NULL,
                codigo INT NOT NULL,
                descripcion VARCHAR(255) NOT NULL,
                marca_baja BOOLEAN NOT NULL DEFAULT false,
                fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                usuario_creacion INT
            )
        """);

        jdbcTemplate.execute("""
            INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, usuario_creacion) VALUES
            (26, 6, 1, 'Mobiliario Escolar y de Oficina', false, 1),
            (27, 6, 2, 'Equipos de Computación y Comunicación', false, 1),
            (28, 6, 3, 'Maquinaria y Equipamiento Pedagógico', false, 1),
            (29, 6, 4, 'Instrumental de Laboratorio y Otros', false, 1)
        """);
        jdbcTemplate.execute("ALTER TABLE conceptos ALTER COLUMN concepto_id RESTART WITH 66");

        // 2. Tabla catalogo_bienes con los 13 bienes iniciales + 12 bienes previos de donación (25 ítems, con 45140 aún en categoría 3)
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

        String[] bienesExistentes = {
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
            "(13, '43150', 'Torno y Cortadora de Banco', 4, 203, 'Maquinaria de carpintería', false)",
            "(14, '43113', 'Mesa para Computadora', 1, 203, 'Mesa escolar con estructura metálica', false)",
            "(15, '43114', 'Armario Metálico de Dos Puertas', 1, 203, 'Armario metálico con cerradura', false)",
            "(16, '43115', 'Vitrina / Librero Escolar', 1, 203, 'Mueble de madera y vidrio', false)",
            "(17, '48111', 'Computadora Portátil (Laptop)', 2, 203, 'Equipo portátil para apoyo docente', false)",
            "(18, '48121', 'Televisor Smart TV 55 Pulgadas', 2, 203, 'Pantalla 4K para apoyo audiovisual', false)",
            "(19, '48131', 'Fotocopiadora Multifuncional', 2, 203, 'Equipo de copiado y escaneo', false)",
            "(20, '48141', 'Sistema de Sonido / Parlante Amplificado', 2, 203, 'Parlante portátil amplificado', false)",
            "(21, '48150', 'Router / Switch de Red Institucional', 2, 203, 'Equipo de conectividad y distribución', false)",
            "(22, '45130', 'Kit Educativo de Robótica y Electrónica', 3, 203, 'Kit didáctico con microcontroladores', false)",
            "(23, '45140', 'Instrumento Musical de Banda Escolar', 3, 203, 'Instrumento de percusión o viento para banda estudiantil', false)",
            "(24, '43160', 'Casillero Metálico Escolar (Locker)', 4, 203, 'Locker metálico de múltiples compartimentos', false)",
            "(25, '43170', 'Calefactor / Estufa Eléctrica de Aula', 4, 203, 'Equipo térmico de seguridad para aulas', false)"
        };

        for (String sqlVal : bienesExistentes) {
            jdbcTemplate.execute(
                "INSERT INTO catalogo_bienes (id_catalogo, codigo_clasificador, nombre_bien, categoria, nivel_recomendado, descripcion, marca_baja) VALUES " + sqlVal
            );
        }
        jdbcTemplate.execute("ALTER TABLE catalogo_bienes ALTER COLUMN id_catalogo RESTART WITH 26");
    }

    @Test
    @DisplayName("Las categorías 5, 6 y 7 se insertan en conceptos (Grupo 6) de forma idempotente sin duplicarse ni alterar 1..4")
    void testCategoriasConceptos_Idempotente() {
        assertEquals(4, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM conceptos WHERE grupo_id = 6", Integer.class));

        // Primera ejecución
        DatabaseSeeder.asegurarCategoriasBienesConceptos(jdbcTemplate);
        assertEquals(7, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM conceptos WHERE grupo_id = 6", Integer.class));

        // Segunda ejecución (idempotencia)
        DatabaseSeeder.asegurarCategoriasBienesConceptos(jdbcTemplate);
        assertEquals(7, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM conceptos WHERE grupo_id = 6", Integer.class));

        // Verificar categorías 1..4 intactas
        assertEquals("Mobiliario Escolar y de Oficina",
            jdbcTemplate.queryForObject("SELECT descripcion FROM conceptos WHERE grupo_id = 6 AND codigo = 1", String.class));
        assertEquals("Equipos de Computación y Comunicación",
            jdbcTemplate.queryForObject("SELECT descripcion FROM conceptos WHERE grupo_id = 6 AND codigo = 2", String.class));

        // Verificar categorías 5, 6 y 7 exactas
        assertEquals("Equipamiento Deportivo y Educación Física",
            jdbcTemplate.queryForObject("SELECT descripcion FROM conceptos WHERE grupo_id = 6 AND codigo = 5", String.class));
        assertEquals("Equipamiento de Educación Musical",
            jdbcTemplate.queryForObject("SELECT descripcion FROM conceptos WHERE grupo_id = 6 AND codigo = 6", String.class));
        assertEquals("Juegos y Material Didáctico",
            jdbcTemplate.queryForObject("SELECT descripcion FROM conceptos WHERE grupo_id = 6 AND codigo = 7", String.class));
    }

    @Test
    @DisplayName("El ítem 45140 se reclasifica de categoría 3 a 6 y los 12 bienes nuevos se cargan idempotentes totalizando 37 ítems")
    void testReclasificacionYAmpliacionCatalogo_Idempotente() {
        // Confirmar estado previo: 25 bienes y 45140 en categoría 3
        assertEquals(25, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes", Integer.class));
        assertEquals(3, jdbcTemplate.queryForObject(
            "SELECT categoria FROM catalogo_bienes WHERE codigo_clasificador = '45140'", Integer.class));

        // Primera ejecución
        DatabaseSeeder.asegurarCatalogoBienesAmpliado(jdbcTemplate);

        assertEquals(37, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes", Integer.class),
            "Debe existir un total exacto de 37 bienes (25 existentes + 12 nuevos)");

        // Segunda ejecución (idempotencia estricta)
        DatabaseSeeder.asegurarCatalogoBienesAmpliado(jdbcTemplate);

        assertEquals(37, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes", Integer.class),
            "Re-ejecutar el seeder no debe duplicar registros");

        // Verificar reclasificación de 45140 (id_catalogo = 23) a categoría 6 y ya NO en 3
        Map<String, Object> itemMusical = jdbcTemplate.queryForMap(
            "SELECT id_catalogo, nombre_bien, categoria FROM catalogo_bienes WHERE codigo_clasificador = '45140'");
        assertEquals(23, ((Number) itemMusical.get("id_catalogo")).intValue());
        assertEquals(6, ((Number) itemMusical.get("categoria")).intValue());
        assertNotEquals(3, ((Number) itemMusical.get("categoria")).intValue());

        // Verificar que originales 1..25 conservan sus IDs intactos
        assertEquals("43110", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 1", String.class));
        assertEquals("48110", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 6", String.class));
        assertEquals("43170", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 25", String.class));

        // Verificar distribución de las nuevas categorías: 5 en Cat 5, 4 en Cat 6 (45140 + 3 nuevos), 4 en Cat 7
        assertEquals(5, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes WHERE categoria = 5", Integer.class));
        assertEquals(4, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes WHERE categoria = 6", Integer.class));
        assertEquals(4, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes WHERE categoria = 7", Integer.class));

        // Verificar unicidad de códigos clasificadores
        List<String> codigos = jdbcTemplate.queryForList("SELECT codigo_clasificador FROM catalogo_bienes", String.class);
        assertEquals(37, codigos.stream().distinct().count(), "Todos los 37 códigos clasificadores deben ser únicos");
    }
}
