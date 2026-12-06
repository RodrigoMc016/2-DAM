package com.shield.utils;

import com.shield.model.Activo;
import com.shield.model.Software;
import com.shield.services.ServiceException;
import com.shield.services.SoftwareService;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.beans.property.SimpleStringProperty;

/** Ventana con el inventario de software de un equipo. */
public final class DialogoSoftware {

    private DialogoSoftware() {
    }

    public static void mostrar(Activo activo) {
        SoftwareService service = new SoftwareService();

        TableView<Software> tabla = new TableView<>();
        TableColumn<Software, String> colNombre = new TableColumn<>("Programa");
        colNombre.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().nombre()));
        TableColumn<Software, String> colVersion = new TableColumn<>("Versión");
        colVersion.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().version() == null ? "" : d.getValue().version()));
        tabla.getColumns().add(colNombre);
        tabla.getColumns().add(colVersion);
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabla.setPlaceholder(new Label("Todavía no hay software registrado en este equipo"));
        tabla.setPrefSize(520, 260);

        TextField txtNombre = new TextField();
        txtNombre.setPromptText("Programa (por ejemplo, Google Chrome)");
        HBox.setHgrow(txtNombre, Priority.ALWAYS);
        TextField txtVersion = new TextField();
        txtVersion.setPromptText("Versión");
        txtVersion.setPrefWidth(110);
        Button btnAnadir = new Button("Añadir");
        btnAnadir.getStyleClass().add("boton-principal");
        Button btnQuitar = new Button("Quitar seleccionado");
        btnQuitar.getStyleClass().add("boton-secundario");
        btnQuitar.setDisable(true);
        Label lblError = new Label();
        lblError.setStyle("-fx-text-fill: #dc2626;");
        lblError.setWrapText(true);

        Runnable recargar = () -> {
            try {
                tabla.getItems().setAll(service.listar(activo.getId()));
            } catch (ServiceException e) {
                lblError.setText(e.getMessage());
            }
        };

        tabla.getSelectionModel().selectedItemProperty()
                .addListener((obs, antes, ahora) -> btnQuitar.setDisable(ahora == null));

        btnAnadir.setOnAction(e -> {
            try {
                service.anadir(activo.getId(), txtNombre.getText(), txtVersion.getText());
                txtNombre.clear();
                txtVersion.clear();
                lblError.setText("");
                recargar.run();
            } catch (ServiceException ex) {
                lblError.setText(ex.getMessage());
            }
        });
        btnQuitar.setOnAction(e -> {
            Software sel = tabla.getSelectionModel().getSelectedItem();
            if (sel == null) {
                return;
            }
            try {
                service.eliminar(sel.id());
                lblError.setText("");
                recargar.run();
            } catch (ServiceException ex) {
                lblError.setText(ex.getMessage());
            }
        });

        HBox alta = new HBox(8, txtNombre, txtVersion, btnAnadir);
        VBox contenido = new VBox(10, tabla, alta, btnQuitar, lblError);
        recargar.run();

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Software de " + activo.getCodigo());
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setContent(contenido);
        dialog.showAndWait();
    }
}
