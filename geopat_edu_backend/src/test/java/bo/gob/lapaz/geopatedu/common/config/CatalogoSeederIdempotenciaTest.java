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
            "(1, '43110', 'Pupitre Unipersonal Metálico', 1, 3, 'Mobiliario escolar con tubo de acero', false)",
            "(2, '43111', 'Escritorio Administrativo de Dirección', 1, 3, 'Escritorio de 3 cajones', false)",
            "(3, '43120', 'Silla Escolar Ergonómica', 1, 2, 'Silla escolar apilable', false)",
            "(4, '43112', 'Mesa Bipersonal de Madera', 1, 2, 'Mesa pedagógica bipersonal', false)",
            "(5, '49110', 'Pizarra Acrílica Mural', 1, 3, 'Pizarra magnética blanca', false)",
            "(6, '48110', 'Computadora de Escritorio Core i7', 2, 3, 'Equipo de cómputo Core i7', false)",
            "(7, '48120', 'Proyector Multimedia Epson', 2, 3, 'Proyector multimedia', false)",
            "(8, '48130', 'Impresora Multifuncional Departamental', 2, 3, 'Impresora multifuncional', false)",
            "(9, '45110', 'Microscopio Binocular Óptico', 3, 3, 'Microscopio biológico profesional', false)",
            "(10, '43130', 'Estante Metálico de Archivo', 4, 3, 'Estante metálico de 5 niveles', false)",
            "(11, '48140', 'Pizarra Interactiva Táctil Smart', 2, 3, 'Pantalla interactiva 65 pulgadas', false)",
            "(12, '45120', 'Balanza de Precisión Analítica', 3, 3, 'Balanza digital de precisión', false)",
            "(13, '43150', 'Torno y Cortadora de Banco', 4, 3, 'Maquinaria de carpintería', false)",
            "(14, '43113', 'Mesa para Computadora', 1, 3, 'Mesa escolar con estructura metálica', false)",
            "(15, '43114', 'Armario Metálico de Dos Puertas', 1, 3, 'Armario metálico con cerradura', false)",
            "(16, '43115', 'Vitrina / Librero Escolar', 1, 3, 'Mueble de madera y vidrio', false)",
            "(17, '48111', 'Computadora Portátil (Laptop)', 2, 3, 'Equipo portátil para apoyo docente', false)",
            "(18, '48121', 'Televisor Smart TV 55 Pulgadas', 2, 3, 'Pantalla 4K para apoyo audiovisual', false)",
            "(19, '48131', 'Fotocopiadora Multifuncional', 2, 3, 'Equipo de copiado y escaneo', false)",
            "(20, '48141', 'Sistema de Sonido / Parlante Amplificado', 2, 3, 'Parlante portátil amplificado', false)",
            "(21, '48150', 'Router / Switch de Red Institucional', 2, 3, 'Equipo de conectividad y distribución', false)",
            "(22, '45130', 'Kit Educativo de Robótica y Electrónica', 3, 3, 'Kit didáctico con microcontroladores', false)",
            "(23, '45140', 'Instrumento Musical de Banda Escolar', 3, 3, 'Instrumento de percusión o viento para banda estudiantil', false)",
            "(24, '43160', 'Casillero Metálico Escolar (Locker)', 4, 3, 'Locker metálico de múltiples compartimentos', false)",
            "(25, '43170', 'Calefactor / Estufa Eléctrica de Aula', 4, 3, 'Equipo térmico de seguridad para aulas', false)"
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

    @Test
    @DisplayName("Sincronización MEFP 2026 actualiza ítems existentes preservando IDs e inserta nuevos alcanzando 48 ítems únicos de forma idempotente")
    void testSincronizacionCatalogoMefp2026_Idempotente() {
        // Cargar los 37 bienes previos
        DatabaseSeeder.asegurarCatalogoBienesAmpliado(jdbcTemplate);
        assertEquals(37, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes", Integer.class));

        // Primera ejecución de sincronización MEFP 2026
        DatabaseSeeder.sincronizarCatalogoMefp2026(jdbcTemplate);

        // 37 preexistentes actualizados + 11 nuevos ítems MEFP = 48 ítems
        assertEquals(48, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes", Integer.class),
                "El catálogo oficial MEFP 2026 debe totalizar exactamente 48 ítems");

        // Segunda ejecución (idempotencia estricta)
        DatabaseSeeder.sincronizarCatalogoMefp2026(jdbcTemplate);
        assertEquals(48, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes", Integer.class),
                "Re-ejecutar sincronizarCatalogoMefp2026 no debe duplicar registros");

        // Verificación de actualización en 43110 (Equipo de Oficina y Muebles - Cat 1)
        assertEquals("43110-01", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 1", String.class));
        assertEquals("Pupitre Unipersonal Metálico", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE id_catalogo = 1", String.class));
        assertEquals(1, jdbcTemplate.queryForObject("SELECT categoria FROM catalogo_bienes WHERE id_catalogo = 1", Integer.class));

        assertEquals("43110-03", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 2", String.class));
        assertEquals("Escritorio de Docente", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE id_catalogo = 2", String.class));
        assertEquals(1, jdbcTemplate.queryForObject("SELECT categoria FROM catalogo_bienes WHERE id_catalogo = 2", Integer.class));

        assertEquals("43110-02", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 3", String.class));
        assertEquals("Silla Escolar Ergonómica", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE id_catalogo = 3", String.class));

        assertEquals("43110-04", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 4", String.class));
        assertEquals("Mesa Bipersonal Escolar", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE id_catalogo = 4", String.class));

        assertEquals("43110-05", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 5", String.class));
        assertEquals("Pizarra Acrílica Mural", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE id_catalogo = 5", String.class));

        assertEquals("43110-06", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 10", String.class));
        assertEquals("Estante Metálico de Biblioteca", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE id_catalogo = 10", String.class));
        assertEquals(1, jdbcTemplate.queryForObject("SELECT categoria FROM catalogo_bienes WHERE id_catalogo = 10", Integer.class), "Estante reclasificado a Cat 1");

        assertEquals("43110-07", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 15", String.class));
        assertEquals("Armario Metálico de Seguridad", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE id_catalogo = 15", String.class));

        // Nuevos ítems en 43110
        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes WHERE codigo_clasificador = '43110-08'", Integer.class));
        assertEquals("Archivador Metálico de 4 Gavetas", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE codigo_clasificador = '43110-08'", String.class));
        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes WHERE codigo_clasificador = '43110-09'", Integer.class));
        assertEquals("Silla Giratoria de Oficina", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE codigo_clasificador = '43110-09'", String.class));

        // Verificación de actualización en 43120 (Equipo de Computación - Cat 2)
        assertEquals("43120-01", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 6", String.class));
        assertEquals("Computadora de Escritorio Completa", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE id_catalogo = 6", String.class));

        assertEquals("43120-02", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 17", String.class));
        assertEquals("Computadora Portátil (Laptop)", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE id_catalogo = 17", String.class));

        assertEquals("43120-03", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 7", String.class));
        assertEquals("Proyector Multimedia (Data Show)", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE id_catalogo = 7", String.class));

        assertEquals("43120-04", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 8", String.class));
        assertEquals("Impresora Multifuncional", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE id_catalogo = 8", String.class));

        assertEquals("43120-05", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 21", String.class));
        assertEquals("Switch / Router de Red Institucional", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE id_catalogo = 21", String.class));

        // Nuevo ítem en 43120
        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes WHERE codigo_clasificador = '43120-06'", Integer.class));
        assertEquals("Estabilizador / UPS de Respaldo", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE codigo_clasificador = '43120-06'", String.class));

        // Verificación de actualización en 43400 (Equipo Médico y de Laboratorio - Cat 4)
        assertEquals("43400-01", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 9", String.class));
        assertEquals("Microscopio Binocular Óptico", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE id_catalogo = 9", String.class));
        assertEquals(4, jdbcTemplate.queryForObject("SELECT categoria FROM catalogo_bienes WHERE id_catalogo = 9", Integer.class), "Microscopio reclasificado a Cat 4");

        assertEquals("43400-02", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 12", String.class));
        assertEquals("Balanza Analítica de Laboratorio", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE id_catalogo = 12", String.class));
        assertEquals(4, jdbcTemplate.queryForObject("SELECT categoria FROM catalogo_bienes WHERE id_catalogo = 12", Integer.class), "Balanza reclasificada a Cat 4");

        // Nuevos ítems en 43400
        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes WHERE codigo_clasificador = '43400-03'", Integer.class));
        assertEquals("Kit de Laboratorio de Física y Química", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE codigo_clasificador = '43400-03'", String.class));
        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes WHERE codigo_clasificador = '43400-04'", Integer.class));
        assertEquals("Botiquín Metálico de Primeros Auxilios", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE codigo_clasificador = '43400-04'", String.class));

        // Verificación de actualización en 43500 (Equipo de Comunicación - Cat 2)
        assertEquals("43500-01", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 20", String.class));
        assertEquals("Equipo de Sonido y Amplificación", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE id_catalogo = 20", String.class));

        assertEquals("43500-02", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 18", String.class));
        assertEquals("Televisor Institucional LED", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE id_catalogo = 18", String.class));

        // Nuevos ítems en 43500
        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes WHERE codigo_clasificador = '43500-03'", Integer.class));
        assertEquals("Sistema de Micrófonos Inalámbricos", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE codigo_clasificador = '43500-03'", String.class));
        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes WHERE codigo_clasificador = '43500-04'", Integer.class));
        assertEquals("Megáfono Portátil Institucional", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE codigo_clasificador = '43500-04'", String.class));

        // Verificación de actualización en 43600 (Equipo Educacional y Recreativo - Cat 5, 6, 7)
        assertEquals("43600-01", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 23", String.class));
        assertEquals("Instrumento Musical de Banda Escolar", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE id_catalogo = 23", String.class));
        assertEquals(6, jdbcTemplate.queryForObject("SELECT categoria FROM catalogo_bienes WHERE id_catalogo = 23", Integer.class));

        assertEquals("43600-02", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 28", String.class));
        assertEquals("Tablero y Aro de Baloncesto", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE id_catalogo = 28", String.class));
        assertEquals(5, jdbcTemplate.queryForObject("SELECT categoria FROM catalogo_bienes WHERE id_catalogo = 28", Integer.class));

        assertEquals("43600-03", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 30", String.class));
        assertEquals("Arco Metálico de Futsal / Deporte", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE id_catalogo = 30", String.class));
        assertEquals(5, jdbcTemplate.queryForObject("SELECT categoria FROM catalogo_bienes WHERE id_catalogo = 30", Integer.class));

        // Nuevo ítem en 43600
        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes WHERE codigo_clasificador = '43600-04'", Integer.class));
        assertEquals("Globo Terráqueo y Material Didáctico Permanente", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE codigo_clasificador = '43600-04'", String.class));
        assertEquals(7, jdbcTemplate.queryForObject("SELECT categoria FROM catalogo_bienes WHERE codigo_clasificador = '43600-04'", Integer.class));

        // Verificación en 43700 (Otra Maquinaria y Equipo - Cat 3)
        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes WHERE codigo_clasificador = '43700-01'", Integer.class));
        assertEquals("Bomba de Agua Eléctrica", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE codigo_clasificador = '43700-01'", String.class));
        assertEquals(3, jdbcTemplate.queryForObject("SELECT categoria FROM catalogo_bienes WHERE codigo_clasificador = '43700-01'", Integer.class));

        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes WHERE codigo_clasificador = '43700-02'", Integer.class));
        assertEquals("Equipo de Limpieza / Aspiradora Industrial", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE codigo_clasificador = '43700-02'", String.class));

        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_bienes WHERE codigo_clasificador = '43700-03'", Integer.class));
        assertEquals("Escalera Metálica de Mantenimiento", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE codigo_clasificador = '43700-03'", String.class));

        assertEquals("43700-04", jdbcTemplate.queryForObject("SELECT codigo_clasificador FROM catalogo_bienes WHERE id_catalogo = 13", String.class));
        assertEquals("Torno y Cortadora de Banco", jdbcTemplate.queryForObject("SELECT nombre_bien FROM catalogo_bienes WHERE id_catalogo = 13", String.class));
        assertEquals(3, jdbcTemplate.queryForObject("SELECT categoria FROM catalogo_bienes WHERE id_catalogo = 13", Integer.class));

        // Unicidad absoluta de los 48 códigos MEFP 2026
        List<String> codigosMefp = jdbcTemplate.queryForList("SELECT codigo_clasificador FROM catalogo_bienes", String.class);
        assertEquals(48, codigosMefp.stream().distinct().count(), "Todos los 48 códigos clasificadores MEFP 2026 deben ser únicos");
    }
}
