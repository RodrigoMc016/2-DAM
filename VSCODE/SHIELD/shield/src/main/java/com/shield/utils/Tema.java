package com.shield.utils;

import javafx.scene.Scene;

import java.net.URL;

/** Tema claro / oscuro. El claro es style.css; el oscuro se añade encima (oscuro.css). */
public final class Tema {

    private static final String CLARO = "/style/style.css";
    private static final String OSCURO = "/style/oscuro.css";

    private Tema() {
    }

    public static String urlClaro() {
        return url(CLARO);
    }

    public static String urlOscuro() {
        return url(OSCURO);
    }

    private static String url(String ruta) {
        URL u = Tema.class.getResource(ruta);
        return u == null ? null : u.toExternalForm();
    }

    /** Deja la escena con el tema guardado en las preferencias. */
    public static void aplicar(Scene scene) {
        String claro = urlClaro();
        String oscuro = urlOscuro();
        if (claro != null && !scene.getStylesheets().contains(claro)) {
            scene.getStylesheets().add(claro);
        }
        if (oscuro != null) {
            scene.getStylesheets().remove(oscuro);
            if (Ajustes.temaOscuro()) {
                scene.getStylesheets().add(oscuro);
            }
        }
    }

    /** Cambia de tema, lo recuerda y devuelve true si ahora es el oscuro. */
    public static boolean alternar(Scene scene) {
        Ajustes.setTemaOscuro(!Ajustes.temaOscuro());
        aplicar(scene);
        return Ajustes.temaOscuro();
    }
}
