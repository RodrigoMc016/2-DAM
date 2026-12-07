package com.shield.controller;

import com.shield.utils.ExportarCsv;
import com.shield.model.CategoriaAuditoria;
import com.shield.model.RegistroAuditoria;
import com.shield.services.AuditoriaService;
import com.shield.services.ServiceException;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import com.shield.utils.DetalleAuditoria;
import javafx.scene.layout.FlowPane;
import javafx.util.StringConverter;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class AuditoriaController {

    private static final String TODAS = "Todas las acciones";

    @FXML private ComboBox<String> cbAccion;
    @FXML private TextField txtBuscar;
    @FXML private FlowPane leyenda;
    @FXML private TableView<RegistroAuditoria> tabla;
    @FXML private TableColumn<RegistroAuditoria, String> colFecha;
    @FXML private TableColumn<RegistroAuditoria, String> colUsuario;
    @FXML private TableColumn<RegistroAuditoria, String> colAccion;
    @FXML private TableColumn<RegistroAuditoria, RegistroAuditoria> colDetalle;
    @FXML private Label lblMensaje;

    private final AuditoriaService service = new AuditoriaService();
    private final ObservableList<RegistroAuditoria> datos = FXCollections.observableArrayList();
    private final FilteredList<RegistroAuditoria> filtrados = new FilteredList<>(datos, r -> true);

    // Leyenda: cada "chip" de color es también un filtro por categoría
    private final ToggleGroup grupoLeyenda = new ToggleGroup();
    private final Map<CategoriaAuditoria, ToggleButton> chips = new EnumMap<>(CategoriaAuditoria.class);
    private ToggleButton chipTodas;

    private boolean iniciando = true;

    @FXML
    public void initialize() {
        colFecha.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().fecha()));
        colUsuario.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().usuario()));
        colAccion.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().accion()));
        colDetalle.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue()));
        colDetalle.setComparator(Comparator.comparing(r -> r.detalle() == null ? "" : r.detalle()));

        // La acción se muestra como etiqueta del color de su categoría
        colAccion.setCellFactory(col -> new TableCell<RegistroAuditoria, String>() {
            @Override
            protected void updateItem(String accion, boolean empty) {
                super.updateItem(accion, empty);
                setText(null);
                if (empty || accion == null) {
                    setGraphic(null);
                } else {
                    Label l = new Label(CategoriaAuditoria.texto(accion));
                    l.getStyleClass().addAll("etiqueta", CategoriaAuditoria.de(accion).claseCss());
                    setGraphic(l);
                }
            }
        });

        // El detalle técnico ("id=1, NUEVA -> ASIGNADA") se muestra como piezas visuales.
        // Al pasar el ratón se ve el texto original.
        colDetalle.setCellFactory(col -> new TableCell<RegistroAuditoria, RegistroAuditoria>() {
            @Override
            protected void updateItem(RegistroAuditoria r, boolean empty) {
                super.updateItem(r, empty);
                setText(null);
                if (empty || r == null) {
                    setGraphic(null);
                    setTooltip(null);
                } else {
                    setGraphic(DetalleAuditoria.componer(r.accion(), r.detalle()));
                    setTooltip(r.detalle() == null || r.detalle().isBlank() ? null : new Tooltip(r.detalle()));
                }
            }
        });

        // Las filas de accesos fallidos se resaltan en rojo claro
        tabla.setRowFactory(t -> new TableRow<RegistroAuditoria>() {
            @Override
            protected void updateItem(RegistroAuditoria r, boolean empty) {
                super.updateItem(r, empty);
                getStyleClass().remove("fila-fallido");
                if (!empty && r != null && CategoriaAuditoria.de(r.accion()) == CategoriaAuditoria.FALLIDO) {
                    getStyleClass().add("fila-fallido");
                }
            }
        });

        SortedList<RegistroAuditoria> ordenados = new SortedList<>(filtrados);
        ordenados.comparatorProperty().bind(tabla.comparatorProperty());
        tabla.setItems(ordenados);

        // En el desplegable se ven los nombres legibles, no LOGIN_FALLIDO
        cbAccion.setConverter(new StringConverter<String>() {
            @Override
            public String toString(String accion) {
                return accion == null || TODAS.equals(accion) ? TODAS : CategoriaAuditoria.texto(accion);
            }

            @Override
            public String fromString(String texto) {
                return texto;
            }
        });

        construirLeyenda();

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
        chipTodas.setSelected(true);
        cbAccion.setValue(TODAS);
        cargar();
    }

    private void cargar() {
        String accion = TODAS.equals(cbAccion.getValue()) ? null : cbAccion.getValue();
        try {
            List<RegistroAuditoria> lista = service.listar(accion, txtBuscar.getText());
            datos.setAll(lista);
            actualizarContadores();
            aplicarFiltro();
        } catch (ServiceException e) {
            datos.clear();
            lblMensaje.setText(e.getMessage());
        }
    }

    // ---------- Leyenda ----------

    private void construirLeyenda() {
        chipTodas = crearChip("Todos", "chip-todas", null);
        chipTodas.setSelected(true);
        for (CategoriaAuditoria c : CategoriaAuditoria.values()) {
            chips.put(c, crearChip(c.etiqueta(), c.claseCss(), c));
        }
        grupoLeyenda.selectedToggleProperty().addListener((obs, antes, ahora) -> {
            if (ahora == null) {
                antes.setSelected(true); // siempre hay un chip marcado
                return;
            }
            aplicarFiltro();
        });
    }

    private ToggleButton crearChip(String texto, String clase, CategoriaAuditoria categoria) {
        ToggleButton chip = new ToggleButton(texto);
        chip.getStyleClass().addAll("chip", clase);
        chip.setUserData(categoria);
        chip.setToggleGroup(grupoLeyenda);
        leyenda.getChildren().add(chip);
        return chip;
    }

    private void actualizarContadores() {
        Map<CategoriaAuditoria, Integer> cuenta = new EnumMap<>(CategoriaAuditoria.class);
        for (RegistroAuditoria r : datos) {
            cuenta.merge(CategoriaAuditoria.de(r.accion()), 1, Integer::sum);
        }
        chipTodas.setText("Todos  " + datos.size());
        for (Map.Entry<CategoriaAuditoria, ToggleButton> e : chips.entrySet()) {
            int n = cuenta.getOrDefault(e.getKey(), 0);
            e.getValue().setText(e.getKey().etiqueta() + "  " + n);
            // "Otros" solo aparece si hay alguna acción sin categoría
            boolean visible = e.getKey() != CategoriaAuditoria.OTROS || n > 0;
            e.getValue().setVisible(visible);
            e.getValue().setManaged(visible);
        }
    }

    private void aplicarFiltro() {
        Object seleccion = grupoLeyenda.getSelectedToggle() == null ? null : grupoLeyenda.getSelectedToggle().getUserData();
        filtrados.setPredicate(r -> seleccion == null || CategoriaAuditoria.de(r.accion()) == seleccion);

        String aviso = datos.size() >= service.limite() ? " (solo los últimos " + service.limite() + ")" : "";
        lblMensaje.setText("Mostrando " + filtrados.size() + " de " + datos.size() + " registros" + aviso);
    }

    @FXML
    private void onExportarCsv() {
        ExportarCsv.exportar(tabla, "auditoria");
    }
}
