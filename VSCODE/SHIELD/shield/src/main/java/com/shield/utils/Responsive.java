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
}
