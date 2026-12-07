package com.shield.utils;

import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.util.Optional;

/**
 * Ventanas modales con el estilo de Shield: confirmaciones, avisos y errores.
 * Además engancha el estilo (hoja de estilos, icono) a cualquier diálogo que se abra.
 */
public final class Dialogos {

    private static final String ICONO_INFO = "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm1 15h-2v-6h2v6zm0-8h-2V7h2v2z";
    private static final String ICONO_AVISO = "M1 21h22L12 2 1 21zm12-3h-2v-2h2v2zm0-4h-2v-4h2v4z";
    private static final String ICONO_ERROR = "M12 2C6.47 2 2 6.47 2 12s4.47 10 10 10 10-4.47 10-10S17.53 2 12 2zm5 13.59L15.59 17 12 13.41 8.41 17 7 15.59 10.59 12 7 8.41 8.41 7 12 10.59 15.59 7 17 8.41 13.41 12 17 15.59z";

    private static boolean instalado;

    private Dialogos() {
    }

    /** Se llama una vez al arrancar: todo diálogo que se abra recibe el estilo de la app. */
    public static synchronized void instalar() {
        if (instalado) {
            return;
        }
        instalado = true;
        Window.getWindows().addListener((ListChangeListener<Window>) cambio -> {
            while (cambio.next()) {
                if (cambio.wasAdded()) {
                    for (Window w : cambio.getAddedSubList()) {
                        estilarVentana(w);
                    }
                }
            }
        });
    }

    private static void estilarVentana(Window w) {
        Scene escena = w.getScene();
        if (escena == null) {
            return;
        }
        Parent raiz = escena.getRoot();
        if (raiz instanceof DialogPane) {
            estilar((DialogPane) raiz);
            if (w instanceof Stage) {
                ((Stage) w).getIcons().setAll(Navegador.iconos());
            }
        }
    }

    private static void estilar(DialogPane panel) {
        String claro = Tema.urlClaro();
        if (claro != null && !panel.getStylesheets().contains(claro)) {
            panel.getStylesheets().add(claro);
        }
        String oscuro = Tema.urlOscuro();
        if (oscuro != null) {
            panel.getStylesheets().remove(oscuro);
            if (Ajustes.temaOscuro()) {
                panel.getStylesheets().add(oscuro);
            }
        }
        if (!panel.getStyleClass().contains("dialogo-shield")) {
            panel.getStyleClass().add("dialogo-shield");
        }
    }

    /** Ventana que tiene el foco (o la primera visible): sirve de "duena" de los diálogos. */
    public static Window ventanaActiva() {
        Window primera = null;
        for (Window w : Window.getWindows()) {
            if (w.isShowing() && w instanceof Stage) {
                if (w.isFocused()) {
                    return w;
                }
                if (primera == null) {
                    primera = w;
                }
            }
        }
        return primera;
    }

    /** Estilo y ventana propietaria para un diálogo creado a mano. Llamar antes de mostrarlo. */
    public static void preparar(Dialog<?> dialogo) {
        estilar(dialogo.getDialogPane());
        Window duena = ventanaActiva();
        if (duena != null && dialogo.getOwner() == null) {
            dialogo.initOwner(duena);
        }
    }

    private static Node icono(String contenido, String clase) {
        SVGPath forma = new SVGPath();
        forma.setContent(contenido);
        forma.getStyleClass().add("dialogo-icono-forma");
        StackPane circulo = new StackPane(forma);
        circulo.getStyleClass().addAll("dialogo-icono", clase);
        return circulo;
    }

    /**
     * Pregunta de sí/no. Con peligro = true el botón de confirmar sale en rojo
     * (para borrar, dar de baja, cerrar definitivamente...).
     */
    public static boolean confirmar(String titulo, String cabecera, String texto, String textoOk, boolean peligro) {
        ButtonType ok = new ButtonType(textoOk, ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alerta = new Alert(Alert.AlertType.NONE, texto, ok, cancelar);
        alerta.setTitle(titulo);
        alerta.setHeaderText(cabecera);
        alerta.setGraphic(icono(peligro ? ICONO_AVISO : ICONO_INFO, peligro ? "dialogo-peligro" : "dialogo-info"));
        preparar(alerta);
        if (peligro) {
            alerta.getDialogPane().getStyleClass().add("peligro");
        }
        return alerta.showAndWait().filter(r -> r == ok).isPresent();
    }

    /**
     * Pide un texto corto (un código, una contraseña...). Devuelve vacío si se cancela.
     * El botón de aceptar no se activa hasta que se escribe algo.
     */
    public static Optional<String> pedir(String titulo, String cabecera, String texto, String sugerencia,
                                         boolean secreto, String textoOk) {
        ButtonType ok = new ButtonType(textoOk, ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        Dialog<String> dialogo = new Dialog<>();
        dialogo.setTitle(titulo);
        dialogo.setHeaderText(cabecera);
        dialogo.setGraphic(icono(ICONO_INFO, "dialogo-info"));
        dialogo.getDialogPane().getButtonTypes().addAll(ok, cancelar);

        TextField campo = secreto ? new PasswordField() : new TextField();
        campo.setPromptText(sugerencia);
        campo.setPrefWidth(320);
        Label etiqueta = new Label(texto);
        etiqueta.setWrapText(true);
        etiqueta.setMaxWidth(360);
        VBox contenido = new VBox(10, etiqueta, campo);
        dialogo.getDialogPane().setContent(contenido);
        dialogo.getDialogPane().lookupButton(ok).disableProperty().bind(campo.textProperty().isEmpty());
        dialogo.setResultConverter(boton -> boton == ok ? campo.getText() : null);
        preparar(dialogo);
        Platform.runLater(campo::requestFocus);
        return dialogo.showAndWait();
    }

    public static void info(String titulo, String texto) {
        mostrar(titulo, null, texto, ICONO_INFO, "dialogo-info");
    }

    public static void aviso(String titulo, String texto) {
        mostrar(titulo, null, texto, ICONO_AVISO, "dialogo-aviso");
    }

    public static void error(String titulo, String texto) {
        mostrar(titulo, null, texto, ICONO_ERROR, "dialogo-peligro");
    }

    private static void mostrar(String titulo, String cabecera, String texto, String forma, String clase) {
        Alert alerta = new Alert(Alert.AlertType.NONE, texto, new ButtonType("Entendido", ButtonBar.ButtonData.OK_DONE));
        alerta.setTitle(titulo);
        alerta.setHeaderText(cabecera == null ? titulo : cabecera);
        alerta.setGraphic(icono(forma, clase));
        preparar(alerta);
        alerta.showAndWait();
    }
}
