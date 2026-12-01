package com.shield.utils;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

import java.util.Map;

/**
 * Gráficos del panel de inicio, con los mismos colores que las etiquetas de la app.
 * Se usan los gráficos que trae JavaFX (PieChart y BarChart), sin librerías extra.
 */
public final class Graficos {

    /** Colores de prioridad / severidad y de estado de incidencia. */
    public static final Map<String, String> COLORES = Map.ofEntries(
            Map.entry("CRITICA", "#ef4444"),
            Map.entry("ALTA", "#f97316"),
            Map.entry("MEDIA", "#eab308"),
            Map.entry("BAJA", "#94a3b8"),
            Map.entry("NUEVA", "#3b82f6"),
            Map.entry("ASIGNADA", "#6366f1"),
            Map.entry("INVESTIGANDO", "#8b5cf6"),
            Map.entry("RESUELTA", "#22c55e"),
            Map.entry("CERRADA", "#cbd5e1"));

    private Graficos() {
    }

    /** Panel blanco con título y subtítulo para colocar un gráfico. */
    public static VBox panel(String titulo, String subtitulo, Node contenido) {
        Label t = new Label(titulo);
        t.getStyleClass().add("panel-titulo");
        Label s = new Label(subtitulo);
        s.getStyleClass().add("subtitulo");
        VBox caja = new VBox(12, new VBox(2, t, s), contenido);
        caja.getStyleClass().addAll("panel", "panel-grafico");
        caja.setPrefWidth(340);
        return caja;
    }

    /**
     * Gráfico circular con hueco (donut): total en el centro y leyenda propia con las cifras.
     */
    public static Node donut(Map<String, Integer> datos, String textoCentro) {
        int total = datos.values().stream().mapToInt(Integer::intValue).sum();
        if (total == 0) {
            return vacio("No hay datos que mostrar");
        }

        PieChart pie = new PieChart();
        pie.setLegendVisible(false);
        pie.setLabelsVisible(false);
        pie.setAnimated(false);
        pie.setStartAngle(90);
        pie.setPrefSize(190, 190);
        pie.setMinSize(190, 190);
        pie.setMaxSize(190, 190);
        pie.getStyleClass().add("grafico-donut");

        datos.forEach((clave, n) -> {
            if (n > 0) {
                PieChart.Data d = new PieChart.Data(Celdas.texto(clave), n);
                pie.getData().add(d);
                colorear(d.getNode(), "-fx-pie-color: " + color(clave) + ";", Celdas.texto(clave) + ": " + n);
            }
        });

        // Hueco central con el total
        Circle hueco = new Circle(52);
        hueco.getStyleClass().add("donut-hueco");
        Label numero = new Label(String.valueOf(total));
        numero.getStyleClass().add("donut-total");
        Label texto = new Label(textoCentro);
        texto.getStyleClass().add("donut-texto");
        VBox centro = new VBox(0, numero, texto);
        centro.setAlignment(Pos.CENTER);
        centro.setMouseTransparent(true);

        StackPane donut = new StackPane(pie, hueco, centro);
        donut.setMinSize(190, 190);

        HBox fila = new HBox(18, donut, leyenda(datos, total));
        fila.setAlignment(Pos.CENTER_LEFT);
        return fila;
    }

    /** Gráfico de barras verticales, una barra por categoría con su color. */
    public static Node barras(Map<String, Integer> datos) {
        int total = datos.values().stream().mapToInt(Integer::intValue).sum();
        if (total == 0) {
            return vacio("No hay datos que mostrar");
        }

        CategoryAxis ejeX = new CategoryAxis();
        NumberAxis ejeY = new NumberAxis();
        ejeY.setMinorTickVisible(false);
        ejeY.setForceZeroInRange(true);
        // Solo números enteros en el eje (no tiene sentido "1,5 incidencias")
        ejeY.setTickLabelFormatter(new NumberAxis.DefaultFormatter(ejeY) {
            @Override
            public String toString(Number n) {
                return n.doubleValue() % 1 == 0 ? String.valueOf(n.intValue()) : "";
            }
        });

        BarChart<String, Number> chart = new BarChart<>(ejeX, ejeY);
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setCategoryGap(14);
        chart.setPrefHeight(230);
        chart.setVerticalGridLinesVisible(false);
        chart.getStyleClass().add("grafico-barras");

        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        chart.getData().add(serie);
        datos.forEach((clave, n) -> {
            XYChart.Data<String, Number> d = new XYChart.Data<>(Celdas.texto(clave), n);
            serie.getData().add(d);
            colorear(d.getNode(), "-fx-bar-fill: " + color(clave) + ";", Celdas.texto(clave) + ": " + n);
            // Por si JavaFX crea la barra un poco más tarde
            d.nodeProperty().addListener((obs, antes, nodo) ->
                    colorear(nodo, "-fx-bar-fill: " + color(clave) + ";", Celdas.texto(clave) + ": " + n));
        });
        return chart;
    }

    // ---------- Ayudantes ----------

    private static VBox leyenda(Map<String, Integer> datos, int total) {
        VBox caja = new VBox(8);
        caja.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(caja, Priority.ALWAYS);
        datos.forEach((clave, n) -> {
            Region punto = new Region();
            punto.getStyleClass().add("leyenda-punto");
            punto.setStyle("-fx-background-color: " + color(clave) + ";");

            Label nombre = new Label(Celdas.texto(clave));
            nombre.getStyleClass().add("leyenda-nombre");
            Region espacio = new Region();
            HBox.setHgrow(espacio, Priority.ALWAYS);
            Label cifra = new Label(n + "  (" + Math.round(n * 100.0 / total) + "%)");
            cifra.getStyleClass().add("leyenda-cifra");

            HBox fila = new HBox(8, punto, nombre, espacio, cifra);
            fila.setAlignment(Pos.CENTER_LEFT);
            if (n == 0) {
                fila.setOpacity(0.45);
            }
            caja.getChildren().add(fila);
        });
        return caja;
    }

    private static void colorear(Node nodo, String estilo, String tooltip) {
        if (nodo != null) {
            nodo.setStyle(estilo);
            Tooltip.install(nodo, new Tooltip(tooltip));
        }
    }

    private static String color(String clave) {
        return COLORES.getOrDefault(clave, "#64748b");
    }

    private static Node vacio(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("chat-vacio");
        StackPane caja = new StackPane(l);
        caja.setMinHeight(190);
        return caja;
    }
}
