package com.shield.controller;

import com.shield.model.Alerta;
import com.shield.services.AlertaService;
import com.shield.services.ServiceException;
import com.shield.utils.Celdas;
import com.shield.utils.ExportarCsv;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

public class AlertasController {

    @FXML private CheckBox chkPendientes;
    @FXML private TableView<Alerta> tabla;
    @FXML private TableColumn<Alerta, String> colSeveridad;
    @FXML private TableColumn<Alerta, String> colTipo;
    @FXML private TableColumn<Alerta, String> colDescripcion;
    @FXML private TableColumn<Alerta, String> colUsuario;
    @FXML private TableColumn<Alerta, String> colEquipo;
    @FXML private TableColumn<Alerta, String> colEstado;
    @FXML private TableColumn<Alerta, String> colFecha;
    @FXML private Button btnRevisar;
    @FXML private Button btnCerrar;
    @FXML private Label lblMensaje;

    private final AlertaService service = new AlertaService();

    @FXML
    public void initialize() {
        colSeveridad.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().severidad()));
        colTipo.setCellValueFactory(d -> new SimpleStringProperty(Celdas.texto(d.getValue().tipo())));
        colDescripcion.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().descripcion()));
        colUsuario.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().usuario()));
        colEquipo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().activo()));
        colEstado.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().estado()));
        colFecha.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().fecha()));

        // Severidad y estado como etiquetas de colores
        colSeveridad.setCellFactory(Celdas.comoEtiqueta());
        colEstado.setCellFactory(Celdas.comoEtiqueta());

        tabla.getSelectionModel().selectedItemProperty().addListener((obs, a, b) -> actualizarBotones());
        actualizarBotones();

        // Al abrir la pantalla se evalúan las reglas y luego se muestra la lista.
        try {
            int nuevas = service.evaluarReglas();
            cargar();
            if (nuevas > 0) {
                lblMensaje.setText(nuevas + " alerta(s) nueva(s) detectada(s)");
            }
        } catch (ServiceException e) {
            lblMensaje.setText(e.getMessage());
        }
    }

    @FXML
    private void onFiltro() {
        cargar();
    }

    @FXML
    private void onEvaluar() {
        try {
            int nuevas = service.evaluarReglas();
            cargar();
            lblMensaje.setText(nuevas == 0 ? "No hay alertas nuevas" : nuevas + " alerta(s) nueva(s) detectada(s)");
        } catch (ServiceException e) {
            lblMensaje.setText(e.getMessage());
        }
    }

    @FXML
    private void onRevisar() {
        Alerta a = tabla.getSelectionModel().getSelectedItem();
        if (a == null) {
            return;
        }
        try {
            service.marcarRevisada(a);
            cargar();
            lblMensaje.setText("Alerta #" + a.id() + " marcada como revisada");
        } catch (ServiceException e) {
            lblMensaje.setText(e.getMessage());
        }
    }

    @FXML
    private void onCerrar() {
        Alerta a = tabla.getSelectionModel().getSelectedItem();
        if (a == null) {
            return;
        }
        try {
            service.cerrar(a);
            cargar();
            lblMensaje.setText("Alerta #" + a.id() + " cerrada");
        } catch (ServiceException e) {
            lblMensaje.setText(e.getMessage());
        }
    }

    private void cargar() {
        try {
            tabla.getItems().setAll(service.listar(chkPendientes.isSelected()));
            lblMensaje.setText(tabla.getItems().size() + " alertas");
        } catch (ServiceException e) {
            tabla.getItems().clear();
            lblMensaje.setText(e.getMessage());
        }
        actualizarBotones();
    }

    private void actualizarBotones() {
        Alerta a = tabla.getSelectionModel().getSelectedItem();
        btnRevisar.setDisable(a == null || !"ABIERTA".equals(a.estado()));
        btnCerrar.setDisable(a == null || "CERRADA".equals(a.estado()));
    }

    @FXML
    private void onExportarCsv() {
        ExportarCsv.exportar(tabla, "alertas");
    }
}
