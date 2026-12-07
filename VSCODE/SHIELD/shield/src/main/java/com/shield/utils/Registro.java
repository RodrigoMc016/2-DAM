package com.shield.utils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Registro de errores de la aplicación.
 * Escribe en la consola y en el archivo ~/.shield/shield0.log (rota a los 1 MB, guarda 3 archivos),
 * así un fallo queda guardado aunque la aplicación se ejecute como .exe sin consola.
 */
public final class Registro {

    private static final Logger LOG = Logger.getLogger("com.shield");

    static {
        System.setProperty("java.util.logging.SimpleFormatter.format",
                "%1$tF %1$tT [%4$s] %2$s - %5$s%6$s%n");
        try {
            Path carpeta = Path.of(System.getProperty("user.home"), ".shield");
            Files.createDirectories(carpeta);
            FileHandler archivo = new FileHandler(carpeta.resolve("shield%g.log").toString(), 1_000_000, 3, true);
            archivo.setFormatter(new SimpleFormatter());
            archivo.setEncoding("UTF-8");
            LOG.addHandler(archivo);
        } catch (IOException | SecurityException e) {
            LOG.log(Level.WARNING, "No se pudo abrir el archivo de registro; solo se usará la consola", e);
        }
    }

    private Registro() {
    }

    /** Error inesperado: se guarda con la traza completa y el método que lo produjo. */
    public static void error(Throwable e) {
        error("Error inesperado", e);
    }

    public static void error(String mensaje, Throwable e) {
        LOG.logp(Level.SEVERE, origen(), null, mensaje, e);
    }

    /** Problema conocido que no impide seguir trabajando (solo se guarda el mensaje). */
    public static void aviso(String mensaje, Throwable e) {
        LOG.logp(Level.WARNING, origen(), null, mensaje + ": " + e.getMessage());
    }

    /** Clase y método que llamaron al registro, para saber de dónde viene el fallo. */
    private static String origen() {
        return StackWalker.getInstance()
                .walk(s -> s.filter(f -> !f.getClassName().equals(Registro.class.getName()))
                        .findFirst()
                        .map(f -> f.getClassName().replace("com.shield.", "") + "." + f.getMethodName())
                        .orElse("?"));
    }
}
