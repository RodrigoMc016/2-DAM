package com.shield.utils;

import com.shield.model.Activo;
import com.shield.model.HallazgoSoftware;
import com.shield.model.Software;
import com.shield.model.Vulnerabilidad;
import com.shield.services.ServiceException;
import com.shield.services.SoftwareService;
import com.shield.services.VulnerabilidadService;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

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
        Button btnVulnerabilidades = new Button("Buscar vulnerabilidades");
        btnVulnerabilidades.getStyleClass().add("boton-secundario");
        Label lblEstado = new Label();
        lblEstado.setWrapText(true);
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
        btnVulnerabilidades.setOnAction(e -> {
            if (tabla.getItems().isEmpty()) {
                lblError.setText("Añade algún programa antes de buscar vulnerabilidades");
                return;
            }
            lblError.setText("");
            lblEstado.setText("Consultando la base de datos NVD… puede tardar unos segundos por programa.");
            btnVulnerabilidades.setDisable(true);
            Segundoplano.ejecutar(
                    () -> new VulnerabilidadService().analizarEquipo(activo.getId()),
                    resultado -> {
                        btnVulnerabilidades.setDisable(false);
                        lblEstado.setText("");
                        mostrarResultado(activo, resultado);
                    },
                    fallo -> {
                        btnVulnerabilidades.setDisable(false);
                        lblEstado.setText("");
                        lblError.setText(fallo.getMessage() == null ? "No se pudo completar el análisis" : fallo.getMessage());
                    });
        });

        HBox alta = new HBox(8, txtNombre, txtVersion, btnAnadir);
        HBox acciones = new HBox(8, btnQuitar, btnVulnerabilidades);
        VBox contenido = new VBox(10, tabla, alta, acciones, lblEstado, lblError);
        recargar.run();

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Software de " + activo.getCodigo());
        Dialogos.preparar(dialog);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setContent(contenido);
        dialog.showAndWait();
    }

    private static void mostrarResultado(Activo activo, List<HallazgoSoftware> resultado) {
        StringBuilder sb = new StringBuilder();
        for (HallazgoSoftware h : resultado) {
            sb.append(h.programa());
            if (h.version() != null && !h.version().isBlank()) {
                sb.append(' ').append(h.version());
            }
            sb.append('\n');
            if (h.error() != null) {
                sb.append("   No se pudo consultar: ").append(h.error()).append("\n\n");
            } else if (h.vulnerabilidades().isEmpty()) {
                sb.append("   Sin coincidencias en la NVD\n\n");
            } else {
                for (Vulnerabilidad v : h.vulnerabilidades()) {
                    sb.append("   ").append(v.cve()).append("  CVSS ").append(v.puntuacion())
                            .append(" (").append(v.severidad()).append(")\n      ")
                            .append(v.descripcion()).append('\n');
                }
                sb.append('\n');
            }
        }
        sb.append("Son coincidencias por nombre: conviene revisar a mano si afectan a la versión instalada.");
        TextArea texto = new TextArea(sb.toString());
        texto.setEditable(false);
        texto.setWrapText(true);
        texto.setPrefSize(640, 380);
        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle("Vulnerabilidades de " + activo.getCodigo());
        alerta.setHeaderText("Resultado del análisis");
        alerta.getDialogPane().setContent(texto);
        Dialogos.preparar(alerta);
        alerta.showAndWait();
    }
}
