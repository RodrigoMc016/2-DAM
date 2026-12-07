package com.shield.utils;

import java.util.prefs.Preferences;

/**
 * Preferencias del usuario en su propio equipo (en Windows se guardan en el registro,
 * en el apartado de Java). Nunca se guardan contraseñas.
 */
public final class Ajustes {

    private static final Preferences PREFS = Preferences.userNodeForPackage(Ajustes.class);

    private static final String OSCURO = "tema.oscuro";
    private static final String USUARIO = "login.usuario";

    private Ajustes() {
    }

    public static boolean temaOscuro() {
        return PREFS.getBoolean(OSCURO, false);
    }

    public static void setTemaOscuro(boolean oscuro) {
        PREFS.putBoolean(OSCURO, oscuro);
    }

    /** Nombre de usuario recordado en la pantalla de inicio de sesión ("" si no hay). */
    public static String usuarioRecordado() {
        return PREFS.get(USUARIO, "");
    }

    public static void setUsuarioRecordado(String usuario) {
        if (usuario == null || usuario.isBlank()) {
            PREFS.remove(USUARIO);
        } else {
            PREFS.put(USUARIO, usuario.trim());
        }
    }
}
