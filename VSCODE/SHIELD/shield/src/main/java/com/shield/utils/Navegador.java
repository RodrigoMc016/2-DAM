package com.shield.utils;

import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Cambia de pantalla (Login, Dashboard) dentro de la misma ventana.
 * Se reutiliza la escena: así la ventana conserva tamaño, posición y si estaba maximizada.
 */
public class Navegador {

    private static final int[] TAMANOS_ICONO = {16, 24, 32, 48, 64, 128, 256};
    private static List<Image> iconos;

    /** Iconos de la aplicación (barra de título y barra de tareas). */
    public static synchronized List<Image> iconos() {
        if (iconos == null) {
            List<Image> lista = new ArrayList<>();
            for (int t : TAMANOS_ICONO) {
                try (InputStream in = Navegador.class.getResourceAsStream("/img/shield-" + t + ".png")) {
                    if (in != null) {
                        lista.add(new Image(in));
                    }
                } catch (IOException e) {
                    // sin icono la aplicación sigue funcionando
                }
            }
            iconos = lista;
        }
        return iconos;
    }

    public static void ir(Stage stage, String fxml, String titulo, double ancho, double alto) throws IOException {
        Parent root = FXMLLoader.load(Navegador.class.getResource("/vistas/" + fxml));

        // Tamaño pedido, limitado a lo que cabe en la pantalla
        Rectangle2D pantalla = Screen.getPrimary().getVisualBounds();
        double anchoFinal = Math.min(ancho, pantalla.getWidth() * 0.96);
        double altoFinal = Math.min(alto, pantalla.getHeight() * 0.96);
        boolean login = fxml.equals("Login.fxml");
        double minAncho = Math.min(login ? 760 : 980, anchoFinal);
        double minAlto = Math.min(login ? 520 : 640, altoFinal);

        Scene scene = stage.getScene();
        boolean primera = scene == null;
        if (primera) {
            scene = new Scene(root, anchoFinal, altoFinal);
            stage.setScene(scene);
        } else {
            scene.setRoot(root);
        }
        Tema.aplicar(scene);

        stage.setTitle(titulo);
        stage.getIcons().setAll(iconos());

        if (primera) {
            stage.centerOnScreen();
        }
        stage.show();

        // El tamaño de la ventana incluye los bordes: se suman a los mínimos de la escena
        double extraAncho = stage.getWidth() - scene.getWidth();
        double extraAlto = stage.getHeight() - scene.getHeight();
        if (Double.isNaN(extraAncho) || extraAncho < 0) {
            extraAncho = 0;
        }
        if (Double.isNaN(extraAlto) || extraAlto < 0) {
            extraAlto = 0;
        }
        stage.setMinWidth(minAncho + extraAncho);
        stage.setMinHeight(minAlto + extraAlto);

        if (!primera && !stage.isMaximized() && !stage.isFullScreen()) {
            stage.setWidth(anchoFinal + extraAncho);
            stage.setHeight(altoFinal + extraAlto);
            stage.centerOnScreen();
        }
    }
}
