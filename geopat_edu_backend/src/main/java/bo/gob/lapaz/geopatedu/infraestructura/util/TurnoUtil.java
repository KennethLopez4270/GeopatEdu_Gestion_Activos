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
        return t.equals("MANANA") || t.equals("1") || t.contains("MANANA");
    }

    /**
     * Sobrecarga para código numérico de turno.
     * 1 = Mañana.
     *
     * @param turno Código numérico de turno
     * @return true si es turno Mañana
     */
    public static boolean esTurnoManana(Integer turno) {
        if (turno == null) {
            return false;
        }
        return turno == 1;
    }

    /**
     * Normaliza cualquier entrada (Integer o String) a su código numérico canónico:
     * 1 = Mañana, 2 = Tarde, 3 = Noche, 4 = Continuo.
     *
     * @param valor Valor original
     * @return Código numérico canónico
     */
    public static Integer normalizarTurno(Object valor) {
        if (valor == null) {
            return null;
        }
        if (valor instanceof Number num) {
            int codigo = num.intValue();
            if (codigo < 1 || codigo > 4) {
                throw new IllegalArgumentException(
                        "El turno escolar debe estar entre 1 y 4 (1=Mañana, 2=Tarde, 3=Noche, 4=Continuo). Valor recibido: " + codigo);
            }
            return codigo;
        }
        String str = valor.toString().trim();
        if (str.isEmpty()) {
            return null;
        }
        if (esTurnoManana(str)) {
            return 1;
        }
        String s = Normalizer.normalize(str, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT);
        if (s.contains("TARDE") || s.equals("2")) {
            return 2;
        }
        if (s.contains("NOCHE") || s.contains("NOCTURNO") || s.equals("3")) {
            return 3;
        }
        if (s.contains("CONTINUO") || s.contains("VESPERTINO") || s.equals("4")) {
            return 4;
        }
        try {
            int parsed = Integer.parseInt(str);
            if (parsed < 1 || parsed > 4) {
                throw new IllegalArgumentException(
                        "El turno escolar debe estar entre 1 y 4 (1=Mañana, 2=Tarde, 3=Noche, 4=Continuo). Valor recibido: " + parsed);
            }
            return parsed;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Turno escolar inválido: '" + str + "'. Valores permitidos: 1=Mañana, 2=Tarde, 3=Noche, 4=Continuo.");
        }
    }
}
