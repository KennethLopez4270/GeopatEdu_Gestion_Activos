package bo.gob.lapaz.geopatedu.common.security;

import java.util.ArrayList;
import java.util.List;

/**
 * Política centralizada de contraseñas institucionales para GEOPAT-EDU.
 * Exige mínimo 8 caracteres, al menos 1 mayúscula, 1 minúscula, 1 número,
 * 1 signo especial y ausencia de espacios en blanco.
 */
public final class PoliticaContrasena {

    public static final String CONTRASENA_POR_DEFECTO = "Password123!";
    public static final int LONGITUD_MINIMA = 8;
    public static final int LONGITUD_MAXIMA = 100;

    private PoliticaContrasena() {
    }

    /**
     * Valida que la contraseña cumpla todos los criterios de seguridad institucional.
     * Lanza {@link IllegalArgumentException} (HTTP 400) detallando los requisitos faltantes.
     */
    public static void validar(String contrasena) {
        if (contrasena == null || contrasena.isEmpty()) {
            throw new IllegalArgumentException("La contraseña es obligatoria.");
        }

        List<String> faltantes = new ArrayList<>();

        if (contrasena.chars().anyMatch(Character::isWhitespace)) {
            faltantes.add("no debe contener espacios en blanco");
        }
        if (contrasena.length() < LONGITUD_MINIMA) {
            faltantes.add("mínimo " + LONGITUD_MINIMA + " caracteres");
        }
        if (contrasena.length() > LONGITUD_MAXIMA) {
            faltantes.add("máximo " + LONGITUD_MAXIMA + " caracteres");
        }
        if (contrasena.chars().noneMatch(ch -> ch >= 'A' && ch <= 'Z')) {
            faltantes.add("al menos 1 letra mayúscula (A-Z)");
        }
        if (contrasena.chars().noneMatch(ch -> ch >= 'a' && ch <= 'z')) {
            faltantes.add("al menos 1 letra minúscula (a-z)");
        }
        if (contrasena.chars().noneMatch(ch -> ch >= '0' && ch <= '9')) {
            faltantes.add("al menos 1 número (0-9)");
        }
        if (contrasena.chars().noneMatch(ch -> !Character.isLetterOrDigit(ch) && !Character.isWhitespace(ch))) {
            faltantes.add("al menos 1 signo o carácter especial (ej. ! @ # $ %)");
        }

        if (!faltantes.isEmpty()) {
            throw new IllegalArgumentException(
                    "La contraseña no cumple la política de seguridad: requiere "
                            + String.join(", ", faltantes) + ".");
        }
    }

    /**
     * Si la contraseña llega nula o vacía, asigna {@link #CONTRASENA_POR_DEFECTO};
     * en caso contrario la valida obligatoriamente con {@link #validar(String)}.
     */
    public static String resolverOValidar(String contrasena) {
        if (contrasena == null || contrasena.isEmpty()) {
            return CONTRASENA_POR_DEFECTO;
        }
        validar(contrasena);
        return contrasena;
    }
}
