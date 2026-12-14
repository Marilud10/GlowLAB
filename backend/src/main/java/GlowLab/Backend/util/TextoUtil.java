package GlowLab.Backend.util;

/** Pequeñas validaciones de texto que usan varios servicios. */
public final class TextoUtil {

    private TextoUtil() { }

    public static boolean tieneTexto(String s) {
        return s != null && !s.isBlank();
    }

    /** Recorta espacios y largo máximo; null si viene vacío. */
    public static String recortar(String s, int max) {
        if (s == null || s.isBlank()) return null;
        String t = s.trim();
        return t.length() > max ? t.substring(0, max) : t;
    }

    public static String soloDigitos(String s) {
        return s == null ? "" : s.replaceAll("\\D", "");
    }

    /** Espera breve tras un intento fallido de inicio de sesión (frena ataques de fuerza bruta). */
    public static void pausaSeguridad() {
        try { Thread.sleep(700); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
    }
}
