package com.shield.utils;

import com.shield.model.Comentario;
import com.shield.model.Incidencia;
import com.shield.security.SesionActual;
import com.shield.services.ComentarioService;
import com.shield.services.ServiceException;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;

/** Ventana con la conversación de una incidencia. */
public final class DialogoComentarios {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private DialogoComentarios() {
    }

    public static void mostrar(Incidencia inc) {
        ComentarioService service = new ComentarioService();
        int yo = SesionActual.getUsuario().getId();

        ListView<Comentario> lista = new ListView<>();
        lista.setPrefSize(560, 280);
        lista.setPlaceholder(new Label("Aún no hay mensajes en esta incidencia"));
        lista.setCellFactory(l -> new ListCell<>() {
            @Override
            protected void updateItem(Comentario c, boolean empty) {
                super.updateItem(c, empty);
                if (empty || c == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                String quien = c.autorId() == yo ? "Tú" : c.autor();
                String fecha = c.fecha() == null ? "" : c.fecha().format(FORMATO);
                Label cabecera = new Label(quien + "  ·  " + fecha);
                cabecera.setStyle("-fx-font-weight: bold; -fx-text-fill: #475569; -fx-font-size: 11px;");
                Label texto = new Label(c.contenido());
                texto.setWrapText(true);
                texto.setMaxWidth(500);
                VBox caja = new VBox(2, cabecera, texto);
                setText(null);
                setGraphic(caja);
            }
        });

        TextArea txtMensaje = new TextArea();
        txtMensaje.setPromptText("Escribe un mensaje...");
        txtMensaje.setPrefRowCount(3);
        txtMensaje.setWrapText(true);
        Button btnEnviar = new Button("Enviar");
        btnEnviar.getStyleClass().add("boton-principal");
        Label lblError = new Label();
        lblError.setStyle("-fx-text-fill: #dc2626;");
        lblError.setWrapText(true);

        Runnable recargar = () -> {
            try {
                lista.getItems().setAll(service.listar(inc.getId()));
                lista.scrollTo(lista.getItems().size() - 1);
            } catch (ServiceException e) {
                lblError.setText(e.getMessage());
            }
        };

        btnEnviar.setOnAction(e -> {
            try {
                service.comentar(inc.getId(), txtMensaje.getText());
                txtMensaje.clear();
                lblError.setText("");
                recargar.run();
            } catch (ServiceException ex) {
                lblError.setText(ex.getMessage());
            }
        });

        VBox contenido = new VBox(10, lista, txtMensaje, btnEnviar, lblError);
        recargar.run();

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Mensajes de la incidencia #" + inc.getId() + " · " + inc.getTitulo());
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setContent(contenido);
        dialog.showAndWait();
    }
}
