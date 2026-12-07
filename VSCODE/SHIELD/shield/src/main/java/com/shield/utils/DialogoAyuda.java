package com.shield.utils;

import com.shield.Version;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;

/** Ventana "Acerca de Shield" con la versión y los atajos de teclado (se abre con F1). */
public final class DialogoAyuda {

    private static final String[][] ATAJOS = {
            {"Ctrl + 1", "Inicio"},
            {"Ctrl + 2", "Incidencias"},
            {"Ctrl + 3", "Chat"},
            {"Ctrl + 4", "Usuarios (administrador)"},
            {"Ctrl + 5", "Activos"},
            {"Ctrl + 6", "Alertas"},
            {"Ctrl + 7", "Auditoría (administrador)"},
            {"Ctrl + 8", "Informes"},
            {"Ctrl + 9", "Mi cuenta"},
            {"Ctrl + K", "Búsqueda global"},
            {"Ctrl + T", "Cambiar entre tema claro y oscuro"},
            {"Ctrl + B", "Plegar o desplegar el menú lateral"},
            {"F5", "Actualizar la pantalla de inicio"},
            {"F1", "Esta ventana"},
    };

    private DialogoAyuda() {
    }

    public static void mostrar() {
        ImageView logo = new ImageView();
        List<Image> iconos = Navegador.iconos();
        for (Image i : iconos) {
            if (i.getWidth() >= 128) {
                logo.setImage(i);
                break;
            }
        }
        logo.setFitWidth(72);
        logo.setFitHeight(72);
        logo.setPreserveRatio(true);

        Label nombre = new Label(Version.NOMBRE + " " + Version.NUMERO);
        nombre.getStyleClass().add("titulo-seccion");
        Label lema = new Label("Gestión de activos y ciberseguridad");
        lema.getStyleClass().add("subtitulo");
        Label tecnologia = new Label("Java " + System.getProperty("java.version")
                + "  ·  JavaFX " + System.getProperty("javafx.version", "21"));
        tecnologia.getStyleClass().add("subtitulo");
        VBox textos = new VBox(4, nombre, lema, tecnologia);
        textos.setAlignment(Pos.CENTER_LEFT);
        HBox cabecera = new HBox(16, logo, textos);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        Label titulo = new Label("Atajos de teclado");
        titulo.getStyleClass().add("panel-titulo");
        GridPane rejilla = new GridPane();
        rejilla.setHgap(18);
        rejilla.setVgap(6);
        for (int i = 0; i < ATAJOS.length; i++) {
            Label tecla = new Label(ATAJOS[i][0]);
            tecla.getStyleClass().add("tecla");
            Label accion = new Label(ATAJOS[i][1]);
            rejilla.add(tecla, 0, i);
            rejilla.add(accion, 1, i);
        }

        VBox contenido = new VBox(16, cabecera, titulo, rejilla);
        contenido.setPadding(new Insets(6, 4, 0, 4));

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Acerca de Shield");
        dialogo.getDialogPane().getButtonTypes().add(new ButtonType("Cerrar", ButtonBar.ButtonData.CANCEL_CLOSE));
        dialogo.getDialogPane().setContent(contenido);
        Dialogos.preparar(dialogo);
        dialogo.showAndWait();
    }
}
