package com.shield.utils;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Conexión a MySQL. Los datos se leen de config.properties, buscándolo por este orden:
 * 1) la ruta indicada con -Dshield.config=...  2) la carpeta del programa (junto al .jar o al .exe)
 * 3) la carpeta desde la que se lanza  4) dentro del propio proyecto (src/main/resources).
 * Así el ejecutable puede llevar su config.properties al lado sin meter la contraseña en el .jar.
 */
public class DBConnection {

    private static final Properties props = new Properties();

    static {
        try {
            if (!cargarDeArchivo() && !cargarDeRecursos()) {
                throw new RuntimeException("No se encuentra config.properties (ponlo junto al programa)");
            }
        } catch (IOException e) {
            throw new RuntimeException("Error leyendo config.properties", e);
        }
    }

    private static boolean cargarDeArchivo() throws IOException {
        for (File candidato : candidatos()) {
            if (candidato != null && candidato.isFile()) {
                try (InputStream in = Files.newInputStream(candidato.toPath())) {
                    props.load(in);
                    return true;
                }
            }
        }
        return false;
    }

    private static File[] candidatos() {
        File deSistema = null;
        String ruta = System.getProperty("shield.config");
        if (ruta != null && !ruta.isBlank()) {
            deSistema = new File(ruta);
        }
        File junto = null;
        try {
            File codigo = new File(DBConnection.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            File carpeta = codigo.isDirectory() ? null : codigo.getParentFile();
            if (carpeta != null) {
                junto = new File(carpeta, "config.properties");
            }
        } catch (Exception e) {
            // si no se puede saber dónde está el programa, se prueba con lo demás
        }
        File actual = new File(System.getProperty("user.dir"), "config.properties");
        return new File[]{deSistema, junto, actual};
    }

    private static boolean cargarDeRecursos() throws IOException {
        try (InputStream in = DBConnection.class.getResourceAsStream("/config.properties")) {
            if (in == null) {
                return false;
            }
            props.load(in);
            return true;
        }
    }

    /** Valor opcional del archivo de configuración (por ejemplo sesion.minutos). */
    public static String propiedad(String clave, String porDefecto) {
        return props.getProperty(clave, porDefecto);
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                props.getProperty("db.url"),
                props.getProperty("db.user"),
                props.getProperty("db.password"));
    }
}
