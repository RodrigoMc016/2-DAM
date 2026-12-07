package com.shield.utils;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Popup;
import javafx.stage.Window;
import javafx.util.Duration;

/** Avisos flotantes que desaparecen solos (arriba a la derecha de la ventana). */
public final class Notificacion {

    public enum Tipo { OK, INFO, AVISO, ERROR }

    private static final double ANCHO = 330;

    private Notificacion() {
    }

    public static void ok(String texto) {
        mostrar(texto, Tipo.OK);
    }

    public static void info(String texto) {
        mostrar(texto, Tipo.INFO);
    }

    public static void aviso(String texto) {
        mostrar(texto, Tipo.AVISO);
    }

    public static void error(String texto) {
        mostrar(texto, Tipo.ERROR);
    }

    public static void mostrar(String texto, Tipo tipo) {
        Window ventana = Dialogos.ventanaActiva();
        if (ventana == null || texto == null || texto.isBlank()) {
            return;
        }
        Label etiqueta = new Label(texto);
        etiqueta.setWrapText(true);
        etiqueta.setPrefWidth(ANCHO);
        etiqueta.setMaxWidth(ANCHO);
        etiqueta.getStyleClass().addAll("toast", "toast-" + tipo.name().toLowerCase());

        // El margen deja sitio a la sombra, que si no se recortaría
        StackPane caja = new StackPane(etiqueta);
        caja.setPadding(new Insets(12));
        caja.getStyleClass().add("root");
        caja.setStyle("-fx-background-color: transparent;");
        String css = Tema.urlClaro();
        if (css != null) {
            caja.getStylesheets().add(css);
        }

        Popup popup = new Popup();
        popup.getContent().add(caja);
        popup.setAutoFix(true);
        double x = ventana.getX() + ventana.getWidth() - ANCHO - 24 - 24;
        double y = ventana.getY() + 52;
        popup.show(ventana, x, y);

        FadeTransition entrada = new FadeTransition(Duration.millis(180), caja);
        entrada.setFromValue(0);
        entrada.setToValue(1);
        PauseTransition espera = new PauseTransition(Duration.seconds(tipo == Tipo.ERROR ? 5 : 3));
        FadeTransition salida = new FadeTransition(Duration.millis(350), caja);
        salida.setFromValue(1);
        salida.setToValue(0);
        SequentialTransition secuencia = new SequentialTransition(entrada, espera, salida);
        secuencia.setOnFinished(e -> popup.hide());
        caja.setOnMouseClicked(e -> {
            secuencia.stop();
            popup.hide();
        });
        secuencia.play();
    }
}
