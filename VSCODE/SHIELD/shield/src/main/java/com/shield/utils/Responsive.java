package com.shield.utils;

import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.scene.Node;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Region;

/** Ayudas para que las pantallas se adapten al tamaño de la ventana. */
public final class Responsive {

    private Responsive() {
    }

    /**
     * Reparte el ancho de un FlowPane entre sus hijos: caben tantas columnas como permita
     * el ancho mínimo y cada tarjeta crece para ocupar todo el espacio disponible.
     *
     * @param minAncho ancho mínimo de cada tarjeta
     * @param limitarAlNumeroDeHijos si es true, con pocas tarjetas estas se estiran para llenar la fila
     */
    public static void repartir(FlowPane panel, double minAncho, boolean limitarAlNumeroDeHijos) {
        Runnable ajustar = () -> {
            double disponible = panel.getWidth() - panel.snappedLeftInset() - panel.snappedRightInset();
            if (disponible <= 0) {
                return;
            }
            double hueco = panel.getHgap();
            int visibles = 0;
            for (Node n : panel.getChildren()) {
                if (n.isManaged()) {
                    visibles++;
                }
            }
            int columnas = (int) Math.max(1, Math.floor((disponible + hueco) / (minAncho + hueco)));
            if (limitarAlNumeroDeHijos && visibles > 0) {
                columnas = Math.min(columnas, visibles);
            }
            double ancho = Math.floor((disponible - hueco * (columnas - 1)) / columnas);
            for (Node n : panel.getChildren()) {
                if (n instanceof Region) {
                    ((Region) n).setPrefWidth(ancho);
                }
            }
        };
        panel.widthProperty().addListener((obs, antes, ahora) -> ajustar.run());
        panel.getChildren().addListener((ListChangeListener<Node>) cambio -> Platform.runLater(ajustar));
        Platform.runLater(ajustar);
    }

    /**
     * Coloca los hijos de un FlowPane todos en una fila si caben con el ancho mínimo indicado;
     * si la ventana es más estrecha, los apila en vertical ocupando todo el ancho.
     * Se usa para los gráficos del inicio.
     */
    public static void filaOColumna(FlowPane panel, double minAncho) {
        Runnable ajustar = () -> {
            // El ancho se toma del contenedor padre (el FlowPane puede ser más ancho que lo visible
            // mientras aparece la barra de desplazamiento). Se dejan 4 px de margen por el redondeo.
            double disponible = panel.getWidth() - panel.snappedLeftInset() - panel.snappedRightInset();
            if (panel.getParent() instanceof Region) {
                Region padre = (Region) panel.getParent();
                double delPadre = padre.getWidth() - padre.snappedLeftInset() - padre.snappedRightInset();
                if (delPadre > 0) {
                    disponible = Math.min(disponible, delPadre);
                }
            }
            disponible -= 4;
            if (disponible <= 0) {
                return;
            }
            double hueco = panel.getHgap();
            int visibles = 0;
            for (Node n : panel.getChildren()) {
                if (n.isManaged()) {
                    visibles++;
                }
            }
            if (visibles == 0) {
                return;
            }
            boolean enFila = visibles * minAncho + hueco * (visibles - 1) <= disponible;
            int columnas = enFila ? visibles : 1;
            double ancho = Math.floor((disponible - hueco * (columnas - 1)) / columnas);
            for (Node n : panel.getChildren()) {
                if (n instanceof Region) {
                    Region r = (Region) n;
                    r.setMinWidth(0);
                    r.setPrefWidth(ancho);
                    r.setMaxWidth(ancho);
                }
            }
        };
        panel.widthProperty().addListener((obs, antes, ahora) -> ajustar.run());
        panel.parentProperty().addListener((obs, antes, padre) -> {
            if (padre instanceof Region) {
                ((Region) padre).widthProperty().addListener((o, a, b) -> ajustar.run());
            }
        });
        if (panel.getParent() instanceof Region) {
            ((Region) panel.getParent()).widthProperty().addListener((o, a, b) -> ajustar.run());
        }
        panel.getChildren().addListener((ListChangeListener<Node>) cambio -> Platform.runLater(ajustar));
        Platform.runLater(ajustar);
    }
}
