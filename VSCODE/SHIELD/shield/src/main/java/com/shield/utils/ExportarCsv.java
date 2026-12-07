package com.shield.utils;

import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Exporta lo que se ve en una tabla a un archivo CSV que Excel abre directamente
 * (separador punto y coma, UTF-8 con marca BOM).
 */
public final class ExportarCsv {

    private static final String SEPARADOR = ";";
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private ExportarCsv() {
    }

    /** Pide dónde guardar y escribe el archivo con las filas que ahora muestra la tabla. */
    public static <T> void exportar(TableView<T> tabla, String nombreBase) {
        if (tabla.getItems().isEmpty()) {
            Notificacion.aviso("No hay filas que exportar");
            return;
        }
        FileChooser selector = new FileChooser();
        selector.setTitle("Exportar a CSV");
        selector.setInitialFileName(nombreBase + "_" + LocalDate.now() + ".csv");
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter("Archivo CSV (Excel)", "*.csv"));
        Window ventana = tabla.getScene() == null ? null : tabla.getScene().getWindow();
        File destino = selector.showSaveDialog(ventana);
        if (destino == null) {
            return;
        }
        try {
            Files.writeString(destino.toPath(), "﻿" + generar(tabla), StandardCharsets.UTF_8);
            Notificacion.ok("Exportadas " + tabla.getItems().size() + " filas a " + destino.getName());
        } catch (IOException e) {
            Dialogos.error("No se pudo exportar", "No se pudo guardar el archivo: " + e.getMessage());
        }
    }

    /** Texto CSV completo: cabecera con las columnas visibles y una línea por fila. */
    public static <T> String generar(TableView<T> tabla) {
        List<TableColumn<T, ?>> columnas = new ArrayList<>();
        for (TableColumn<T, ?> c : tabla.getColumns()) {
            if (c.isVisible()) {
                columnas.add(c);
            }
        }
        StringBuilder sb = new StringBuilder();
        List<String> cabecera = new ArrayList<>();
        for (TableColumn<T, ?> c : columnas) {
            cabecera.add(c.getText());
        }
        sb.append(linea(cabecera));
        for (T fila : tabla.getItems()) {
            List<String> celdas = new ArrayList<>();
            for (TableColumn<T, ?> c : columnas) {
                celdas.add(valor(c.getCellData(fila)));
            }
            sb.append(linea(celdas));
        }
        return sb.toString();
    }

    private static String valor(Object v) {
        if (v == null) {
            return "";
        }
        if (v instanceof Enum) {
            return Celdas.texto(((Enum<?>) v).name());
        }
        if (v instanceof LocalDateTime) {
            return ((LocalDateTime) v).format(FECHA_HORA);
        }
        return v.toString();
    }

    /** Une las celdas de una fila, ya escapadas, y termina la línea. */
    public static String linea(List<String> celdas) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < celdas.size(); i++) {
            if (i > 0) {
                sb.append(SEPARADOR);
            }
            sb.append(escapar(celdas.get(i)));
        }
        return sb.append("\r\n").toString();
    }

    /**
     * Prepara un texto para una celda CSV. Si empieza por = + - @ se le antepone una comilla
     * simple para que Excel no lo interprete como fórmula (el texto de auditoría o de
     * incidencias lo escriben los usuarios y no es de fiar).
     */
    public static String escapar(String texto) {
        if (texto == null) {
            return "";
        }
        String t = texto;
        if (!t.isEmpty() && "=+-@\t\r".indexOf(t.charAt(0)) >= 0 && !esNumero(t)) {
            t = "'" + t;
        }
        if (t.contains(SEPARADOR) || t.contains("\"") || t.contains("\n") || t.contains("\r")) {
            t = "\"" + t.replace("\"", "\"\"") + "\"";
        }
        return t;
    }

    private static boolean esNumero(String t) {
        try {
            Double.parseDouble(t.replace(',', '.'));
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
