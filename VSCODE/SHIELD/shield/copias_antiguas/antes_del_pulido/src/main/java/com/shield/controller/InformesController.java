package com.shield.controller;

import com.shield.model.InformeMensual;
import com.shield.services.InformePdf;
import com.shield.services.InformeService;
import com.shield.services.ServiceException;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.stage.FileChooser;

import java.io.File;
import java.time.LocalDate;
import java.util.stream.IntStream;

public class InformesController {

    @FXML private ComboBox<Integer> cmbMes;
    @FXML private ComboBox<Integer> cmbAnio;
    @FXML private Label lblResumen;
    @FXML private Label lblMensaje;

    private final InformeService service = new InformeService();

    @FXML
    public void initialize() {
        LocalDate hoy = LocalDate.now();
        cmbMes.setItems(FXCollections.observableArrayList(IntStream.rangeClosed(1, 12).boxed().toList()));
        cmbMes.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(Integer m) { return m == null ? "" : InformePdf.nombreMes(m); }
            @Override public Integer fromString(String s) { return null; }
        });
        cmbAnio.setItems(FXCollections.observableArrayList(
                IntStream.rangeClosed(hoy.getYear() - 4, hoy.getYear()).boxed().toList()));
        cmbMes.setValue(hoy.getMonthValue());
        cmbAnio.setValue(hoy.getYear());
        cmbMes.valueProperty().addListener((o, a, b) -> actualizar());
        cmbAnio.valueProperty().addListener((o, a, b) -> actualizar());
        actualizar();
    }

    private void actualizar() {
        if (cmbMes.getValue() == null || cmbAnio.getValue() == null) {
            return;
        }
        try {
            InformeMensual r = service.cargar(cmbAnio.getValue(), cmbMes.getValue());
            lblResumen.setText(r.incidenciasNuevas() + " incidencias abiertas, " + r.incidenciasResueltas() + " resueltas, "
                    + r.alertasGeneradas() + " alertas y " + r.accesosFallidos() + " accesos fallidos en "
                    + InformePdf.nombreMes(r.mes()).toLowerCase() + " de " + r.anio() + ".");
            mensaje("", false);
        } catch (ServiceException e) {
            lblResumen.setText("");
            mensaje(e.getMessage(), true);
        }
    }

    @FXML
    private void onExportar() {
        if (cmbMes.getValue() == null || cmbAnio.getValue() == null) {
            return;
        }
        FileChooser fc = new FileChooser();
        fc.setTitle("Guardar informe");
        fc.setInitialFileName(String.format("Informe_Shield_%d_%02d.pdf", cmbAnio.getValue(), cmbMes.getValue()));
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Documento PDF", "*.pdf"));
        File destino = fc.showSaveDialog(lblMensaje.getScene().getWindow());
        if (destino == null) {
            return;
        }
        try {
            service.exportar(cmbAnio.getValue(), cmbMes.getValue(), destino.toPath());
            mensaje("Informe guardado en " + destino.getName(), false);
        } catch (ServiceException e) {
            mensaje(e.getMessage(), true);
        }
    }

    private void mensaje(String texto, boolean error) {
        lblMensaje.setText(texto);
        lblMensaje.setStyle(error ? "-fx-text-fill: #dc2626;" : "-fx-text-fill: #16a34a;");
    }
}
