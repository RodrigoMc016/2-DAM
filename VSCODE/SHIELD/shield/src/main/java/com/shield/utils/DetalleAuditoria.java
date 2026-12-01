package com.shield.utils;

import com.shield.model.CategoriaAuditoria;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

import java.util.Map;

/**
 * Convierte el texto técnico guardado en auditoria.detalle
 * (por ejemplo "id=1, INVESTIGANDO -> RESUELTA") en una fila visual:
 *
 *   [Incidencia #1]  (Investigando) → (Resuelta)
 *
 * Formatos que entiende (separados por ", "):
 *   id=5            -> referencia "Incidencia #5", "Activo #5", "Usuario #5"...
 *   A -> B          -> etiqueta A, flecha, etiqueta B (con colores si son estados)
 *   clave=valor     -> "Técnico  tecnico1", "Prioridad (Alta)"...
 *   texto libre     -> se muestra tal cual (en rojo si es un acceso fallido)
 */
public final class DetalleAuditoria {

    private static final Map<String, String> CLAVES = Map.of(
            "codigo", "Equipo",
            "activo", "Equipo",
            "usuario", "Usuario",
            "username", "Usuario",
            "tecnico", "Técnico",
            "tipo", "Tipo",
            "prioridad", "Prioridad",
            "rol", "Rol",
            "estado", "Estado");

    private DetalleAuditoria() {
    }

    public static Node componer(String accion, String detalle) {
        HBox fila = new HBox(6);
        fila.setAlignment(Pos.CENTER_LEFT);
        CategoriaAuditoria categoria = CategoriaAuditoria.de(accion);

        if (detalle == null || detalle.isBlank()) {
            fila.getChildren().add(texto(textoVacio(categoria), "detalle-vacio"));
            return fila;
        }

        for (String parte : detalle.split(",\\s*")) {
            parte = parte.trim();
            if (parte.contains("->")) {
                // Cambio de estado: A -> B
                String[] ab = parte.split("\\s*->\\s*", 2);
                fila.getChildren().addAll(valor(ab[0]), texto("→", "detalle-flecha"), valor(ab[1]));
            } else if (parte.contains("=")) {
                String[] kv = parte.split("=", 2);
                anadirClaveValor(fila, kv[0].trim(), kv[1].trim(), categoria);
            } else {
                // Texto libre (motivo de un acceso fallido, etc.)
                fila.getChildren().add(texto(parte,
                        categoria == CategoriaAuditoria.FALLIDO ? "detalle-error" : "detalle-texto"));
            }
        }
        return fila;
    }

    private static void anadirClaveValor(HBox fila, String clave, String valor, CategoriaAuditoria categoria) {
        switch (clave) {
            case "id" -> fila.getChildren().add(texto(entidad(categoria) + " #" + valor, "detalle-ref"));
            case "usuario", "username", "tecnico" -> fila.getChildren().addAll(
                    texto(CLAVES.get(clave), "detalle-clave"), texto(valor, "detalle-usuario"));
            case "de" -> fila.getChildren().add(texto(valor, "detalle-usuario"));          // reasignación: de=x
            case "a" -> fila.getChildren().addAll(texto("→", "detalle-flecha"),             //               a=y
                    texto(valor, "detalle-usuario"));
            case "tipo", "prioridad", "rol", "estado" -> fila.getChildren().addAll(
                    texto(CLAVES.get(clave), "detalle-clave"), Celdas.etiqueta(valor));
            default -> fila.getChildren().addAll(
                    texto(CLAVES.getOrDefault(clave, clave), "detalle-clave"), texto(valor, "detalle-valor"));
        }
    }

    /** Un valor suelto: si es un código en MAYÚSCULAS (RESUELTA, EN_USO...) va como etiqueta de color. */
    private static Node valor(String v) {
        if (v.matches("[A-Z_]+")) {
            return Celdas.etiqueta(v);
        }
        return texto(v, v.contains("#") ? "detalle-ref" : "detalle-valor");
    }

    private static String entidad(CategoriaAuditoria categoria) {
        return switch (categoria) {
            case INCIDENCIAS -> "Incidencia";
            case ACTIVOS -> "Activo";
            case USUARIOS -> "Usuario";
            case ALERTAS -> "Alerta";
            default -> "Registro";
        };
    }

    private static String textoVacio(CategoriaAuditoria categoria) {
        return switch (categoria) {
            case ACCESO -> "Entró en la aplicación";
            case SESION -> "Salió de la aplicación";
            default -> "Sin detalles";
        };
    }

    private static Label texto(String t, String clase) {
        Label l = new Label(t);
        l.getStyleClass().add(clase);
        return l;
    }
}
