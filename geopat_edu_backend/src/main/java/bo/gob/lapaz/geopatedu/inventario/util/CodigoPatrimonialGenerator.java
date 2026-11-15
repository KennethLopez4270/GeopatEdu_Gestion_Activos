package bo.gob.lapaz.geopatedu.inventario.util;

/**
 * Generador y validador de Código Patrimonial Institucional GAMLP (15 Dígitos Numéricos Puros).
 * Estructura Inmutable Oficial:
 * - Dígitos 1 y 2: Prefijo institucional constante "10"
 * - Dígitos 3 al 14: Secuencia correlativa numérica rellenada a 12 posiciones con ceros a la izquierda (ej. 000000000001)
 * - Dígito 15: Dígito verificador calculado mediante el Algoritmo de Luhn (Módulo 10)
 *
 * Ejemplos:
 * Correlativo 1 -> 10000000000001 + Luhn 7 = 100000000000017
 * Correlativo 2 -> 10000000000002 + Luhn 5 = 100000000000025
 * Correlativo 3 -> 10000000000003 + Luhn 3 = 100000000000033
 * Correlativo 4 -> 10000000000004 + Luhn 1 = 100000000000041
 * Correlativo 5 -> 10000000000005 + Luhn 9 = 100000000000059
 */
public final class CodigoPatrimonialGenerator {

    public static final String PREFIJO_INSTITUCIONAL = "10";

    private CodigoPatrimonialGenerator() {
    }

    /**
     * Genera un código patrimonial único de 15 dígitos numéricos para la secuencia dada.
     */
    public static String generarCodigo15Digitos(long secuencia) {
        String base14 = PREFIJO_INSTITUCIONAL + String.format("%012d", secuencia);
        int luhn = calcularDigitoLuhn(base14);
        return base14 + luhn;
    }

    /**
     * Sobrecarga de compatibilidad hacia atrás si se envían año y mes (ignora descriptivos para garantizar llave pura).
     */
    public static String generarCodigo15Digitos(int anio, int mes, long secuencia) {
        return generarCodigo15Digitos(secuencia);
    }

    /**
     * Calcula el dígito verificador Módulo 10 / Luhn para los primeros 14 dígitos numéricos.
     */
    public static int calcularDigitoLuhn(String primeros14) {
        if (primeros14 == null || primeros14.length() != 14 || !primeros14.matches("\\d{14}")) {
            throw new IllegalArgumentException("Se requieren exactamente 14 dígitos numéricos para calcular el dígito verificador");
        }
        int sum = 0;
        for (int i = primeros14.length() - 1; i >= 0; i--) {
            int d = Character.getNumericValue(primeros14.charAt(i));
            boolean duplicar = (primeros14.length() - 1 - i) % 2 == 0;
            if (duplicar) {
                d *= 2;
            }
            sum += d;
        }
        int rem = sum % 10;
        return (10 - rem) % 10;
    }

    /**
     * Valida si un código patrimonial cumple con los 15 dígitos numéricos y el dígito verificador.
     */
    public static boolean esValido15Digitos(String codigo) {
        if (codigo == null || codigo.length() != 15 || !codigo.matches("\\d{15}")) {
            return false;
        }
        String primeros14 = codigo.substring(0, 14);
        int digitoEsperado = calcularDigitoLuhn(primeros14);
        int digitoReal = Character.getNumericValue(codigo.charAt(14));
        return digitoEsperado == digitoReal;
    }
}
