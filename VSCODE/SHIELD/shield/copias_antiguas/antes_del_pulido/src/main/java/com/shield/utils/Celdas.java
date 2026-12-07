package com.shield.utils;

import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.util.Callback;

import java.util.Map;

/**
 * Piezas visuales reutilizables: etiquetas de colores (prioridad, estado, rol...)
 * y avatares con iniciales.
 */
public final class Celdas {

    /** Texto bonito para los valores que vienen de la base de datos en MAYÚSCULAS. */
    private static final Map<String, String> TEXTOS = Map.ofEntries(
            Map.entry("CRITICA", "Crítica"),
            Map.entry("ALTA", "Alta"),
            Map.entry("MEDIA", "Media"),
            Map.entry("BAJA", "Baja"),
            Map.entry("NUEVA", "Nueva"),
            Map.entry("ASIGNADA", "Asignada"),
            Map.entry("INVESTIGANDO", "Investigando"),
            Map.entry("RESUELTA", "Resuelta"),
            Map.entry("CERRADA", "Cerrada"),
            Map.entry("ABIERTA", "Abierta"),
            Map.entry("REVISADA", "Revisada"),
            Map.entry("DISPONIBLE", "Disponible"),
            Map.entry("EN_USO", "En uso"),
            Map.entry("REPARACION", "Reparación"),
            Map.entry("ADMIN", "Administrador"),
            Map.entry("TECNICO", "Técnico"),
            Map.entry("EMPLEADO", "Empleado"),
            Map.entry("TECNICA", "Técnica"),
            Map.entry("SEGURIDAD", "Seguridad"));

    private Celdas() {
    }

    /** Convierte "EN_USO" en "En uso", "TECNICO" en "Técnico", etc. */
    public static String texto(String valor) {
        if (valor == null || valor.isBlank()) {
            return "";
        }
        String bonito = TEXTOS.get(valor.toUpperCase());
        if (bonito != null) {
            return bonito;
        }
        String limpio = valor.replace('_', ' ').toLowerCase();
        return Character.toUpperCase(limpio.charAt(0)) + limpio.substring(1);
    }

    /** Etiqueta redondeada con el color que corresponde al valor (ver style.css). */
    public static Label etiqueta(String valor) {
        Label l = new Label(texto(valor));
        l.getStyleClass().addAll("etiqueta", "etiqueta-" + valor.trim().toLowerCase().replace(' ', '_'));
        return l;
    }

    /** Fábrica de celdas para mostrar una columna de texto como etiqueta de color. */
    public static <S> Callback<TableColumn<S, String>, TableCell<S, String>> comoEtiqueta() {
        return columna -> new TableCell<S, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                if (empty || item == null || item.isBlank()) {
                    setGraphic(null);
                } else {
                    setGraphic(etiqueta(item));
                }
            }
        };
    }

    /** Iniciales de un nombre: "Rodrigo Monterrubio" -> "RM". */
    public static String iniciales(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return "?";
        }
        String[] partes = nombre.trim().split("\\s+");
        String ini = partes[0].substring(0, 1);
        if (partes.length > 1) {
            ini += partes[1].substring(0, 1);
        }
        return ini.toUpperCase();
    }

    /** Cada usuario tiene siempre el mismo color de avatar. */
    public static String claseAvatar(int usuarioId) {
        return "avatar-color-" + Math.floorMod(usuarioId, 6);
    }

    /** Círculo de color con las iniciales del usuario. */
    public static Label avatar(int usuarioId, String nombre, boolean pequeno) {
        Label l = new Label(iniciales(nombre));
        l.getStyleClass().addAll("avatar", claseAvatar(usuarioId));
        if (pequeno) {
            l.getStyleClass().add("avatar-pequeno");
        }
        return l;
    }

    /** Avatar del canal general del chat. */
    public static Label avatarGeneral() {
        Label l = new Label("#");
        l.getStyleClass().addAll("avatar", "avatar-general");
        return l;
    }
}
