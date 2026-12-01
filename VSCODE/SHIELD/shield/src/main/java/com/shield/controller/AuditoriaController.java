package com.shield.controller;

import com.shield.model.RegistroAuditoria;
import com.shield.services.AuditoriaService;
import com.shield.services.ServiceException;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;

public class AuditoriaController {

    private static final String TODAS = "Todas las acciones";

    @FXML private ComboBox<String> cbAccion;
    @FXML private TextField txtBuscar;
    @FXML private TableView<RegistroAuditoria> tabla;
    @FXML private TableColumn<RegistroAuditoria, String> colFecha;
    @FXML private TableColumn<RegistroAuditoria, String> colUsuario;
    @FXML private TableColumn<RegistroAuditoria, String> colAccion;
    @FXML private TableColumn<RegistroAuditoria, String> colDetalle;
    @FXML private Label lblMensaje;

    private final AuditoriaService service = new AuditoriaService();
    private boolean iniciando = true;

    @FXML
    public void initialize() {
        colFecha.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().fecha()));
        colUsuario.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().usuario()));
        colAccion.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().accion()));
        colDetalle.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().detalle()));

        try {
            cbAccion.getItems().add(TODAS);
            cbAccion.getItems().addAll(service.acciones());
            cbAccion.setValue(TODAS);
        } catch (ServiceException e) {
            lblMensaje.setText(e.getMessage());
        }
        iniciando = false;
        cargar();
    }

    @FXML
    private void onBuscar() {
        if (!iniciando) {
            cargar();
        }
    }

    @FXML
    private void onLimpiar() {
        txtBuscar.clear();
        cbAccion.setValue(TODAS);
        cargar();
    }

    private void cargar() {
        String accion = TODAS.equals(cbAccion.getValue()) ? null : cbAccion.getValue();
        try {
            List<RegistroAuditoria> lista = service.listar(accion, txtBuscar.getText());
            tabla.getItems().setAll(lista);
            String aviso = lista.size() >= service.limite()
                    ? " (se muestran los últimos " + service.limite() + ")" : "";
            lblMensaje.setText(lista.size() + " registros" + aviso);
        } catch (ServiceException e) {
            tabla.getItems().clear();
            lblMensaje.setText(e.getMessage());
        }
    }
}
