package bo.gob.lapaz.geopatedu.inventario.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CodigoPatrimonialGeneratorTest {

    @Test
    @DisplayName("Debe generar exactamente la secuencia oficial de 15 dígitos numéricos GAMLP")
    void testSecuenciaExacta15Digitos() {
        assertEquals("100000000000017", CodigoPatrimonialGenerator.generarCodigo15Digitos(1));
        assertEquals("100000000000025", CodigoPatrimonialGenerator.generarCodigo15Digitos(2));
        assertEquals("100000000000033", CodigoPatrimonialGenerator.generarCodigo15Digitos(3));
        assertEquals("100000000000041", CodigoPatrimonialGenerator.generarCodigo15Digitos(4));
        assertEquals("100000000000059", CodigoPatrimonialGenerator.generarCodigo15Digitos(5));
    }

    @Test
    @DisplayName("Debe validar correctamente códigos válidos e inválidos de 15 dígitos")
    void testValidacionLuhn15Digitos() {
        assertTrue(CodigoPatrimonialGenerator.esValido15Digitos("100000000000017"));
        assertTrue(CodigoPatrimonialGenerator.esValido15Digitos("100000000000025"));
        assertTrue(CodigoPatrimonialGenerator.esValido15Digitos("100000000000033"));
        assertTrue(CodigoPatrimonialGenerator.esValido15Digitos("100000000000041"));
        assertTrue(CodigoPatrimonialGenerator.esValido15Digitos("100000000000059"));

        // Códigos con dígito verificador adulterado
        assertFalse(CodigoPatrimonialGenerator.esValido15Digitos("100000000000018"));
        assertFalse(CodigoPatrimonialGenerator.esValido15Digitos("100000000000010"));
        assertFalse(CodigoPatrimonialGenerator.esValido15Digitos("PAT-10000000001"));
        assertFalse(CodigoPatrimonialGenerator.esValido15Digitos(""));
        assertFalse(CodigoPatrimonialGenerator.esValido15Digitos(null));
    }
}

