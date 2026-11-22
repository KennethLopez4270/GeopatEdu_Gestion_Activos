package bo.gob.lapaz.geopatedu.infraestructura.util;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Utilidad para normalización y validación de turnos escolares.
 * Soporta representaciones numéricas (1=Mañana, 2=Tarde, 3=Noche) y textuales tolerantes a tildes y mayúsculas.
 */
public final class TurnoUtil {

    private TurnoUtil() {}

    /**
     * Determina si el texto proporcionado corresponde al turno Mañana.
     * Tolerante a tildes, espacios y mayúsculas/minúsculas ("MAÑANA", "MANANA", "Mañana", "1", etc.).
     *
     * @param turno Texto o representación del turno
     * @return true si es turno Mañana
     */
    public static boolean esTurnoManana(String turno) {
        if (turno == null || turno.isBlank()) {
            return false;
        }
        String t = Normalizer.normalize(turno, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .trim()
                .toUpperCase(Locale.ROOT);
        return t.equals("MANANA") || t.equals("1") || t.equals("101") || t.equals("301") || t.contains("MANANA");
    }

    /**
     * Sobrecarga para código numérico de turno.
     * 1 = Mañana (también homologado con 101 y 301 de catálogos históricos).
     *
     * @param turno Código numérico de turno
     * @return true si es turno Mañana
     */
    public static boolean esTurnoManana(Integer turno) {
        if (turno == null) {
            return false;
        }
        return turno == 1 || turno == 101 || turno == 301;
    }

    /**
     * Normaliza cualquier entrada (Integer o String) a su código numérico canónico:
     * 1 = Mañana, 2 = Tarde, 3 = Noche.
     *
     * @param valor Valor original
     * @return Código numérico canónico
     */
    public static Integer normalizarTurno(Object valor) {
        if (valor == null) {
            return null;
        }
        if (valor instanceof Number num) {
            int n = num.intValue();
            if (n == 101 || n == 301) return 1;
            if (n == 102 || n == 302) return 2;
            if (n == 103 || n == 303) return 3;
            return n;
        }
        String str = valor.toString().trim();
        if (esTurnoManana(str)) {
            return 1;
        }
        String s = Normalizer.normalize(str, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT);
        if (s.contains("TARDE") || s.equals("2") || s.equals("102") || s.equals("302")) {
            return 2;
        }
        if (s.contains("NOCHE") || s.contains("NOCTURNO") || s.equals("3") || s.equals("103") || s.equals("303")) {
            return 3;
        }
        try {
            return Integer.parseInt(str);
        } catch (NumberFormatException e) {
            return 1;
        }
    }
}
