package com.shield.utils;

/** Texto pendiente de aplicar en la sección a la que salta la búsqueda global (Ctrl+K). */
public final class BusquedaGlobal {

    private static String pendiente;

    private BusquedaGlobal() {
    }

    public static void fijar(String texto) {
        pendiente = texto;
    }

    /** Devuelve el texto pendiente una sola vez (null si no hay). */
    public static String consumir() {
        String t = pendiente;
        pendiente = null;
        return t;
    }
}
