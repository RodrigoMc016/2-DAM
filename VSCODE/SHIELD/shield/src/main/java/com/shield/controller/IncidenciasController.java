package com.shield.controller;

import com.shield.services.Sla;
import com.shield.utils.Celdas;
import com.shield.utils.ExportarCsv;
import com.shield.utils.Dialogos;
import com.shield.model.Activo;
import com.shield.model.EstadoIncidencia;
import com.shield.model.Incidencia;
import com.shield.model.Prioridad;
import com.shield.model.Rol;
import com.shield.model.TipoIncidencia;
import com.shield.model.Usuario;
import com.shield.security.SesionActual;
import com.shield.services.IncidenciaService;
import com.shield.services.ServiceException;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class IncidenciasController {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML
    private TableView<Incidencia> tabla;
    @FXML
    private TableColumn<Incidencia, Number> colId;
    @FXML
    private TableColumn<Incidencia, String> colTitulo;
    @FXML
    private TableColumn<Incidencia, String> colTipo;
    @FXML
    private TableColumn<Incidencia, String> colPrioridad;
    @FXML
    private TableColumn<Incidencia, String> colEstado;
    @FXML
    private TableColumn<Incidencia, String> colCreador;
    @FXML
    private TableColumn<Incidencia, String> colTecnico;
    @FXML
    private TableColumn<Incidencia, String> colActivo;
    @FXML
    private TableColumn<Incidencia, String> colFecha;
    @FXML
    private TableColumn<Incidencia, String> colSla;
    @FXML
    private TextField txtBuscar;
    @FXML
    private CheckBox chkAbiertas;
    @FXML
    private Button btnDetalle;

    @FXML
    private Button btnMensajes;
    @FXML
    private Button btnAsignar;
    @FXML
    private Button btnAvanzar;
    @FXML
    private Button btnReabrir;
    @FXML
    private Button btnPrioridad;
    @FXML
    private Label lblMensaje;

    private final IncidenciaService service = new IncidenciaService();
    private final ObservableList<Incidencia> datos = FXCollections.observableArrayList();
    private FilteredList<Incidencia> filtradas;
    private boolean gestor;

    @FXML
    public void initialize() {
        gestor = SesionActual.tieneRol(Rol.ADMIN) || SesionActual.tieneRol(Rol.TECNICO);

        colId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getId()));
        colTitulo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTitulo()));
        colTipo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTipo().toString()));
        colTipo.setCellFactory(Celdas.comoEtiqueta());
        colPrioridad.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPrioridad().toString()));
        colPrioridad.setCellFactory(Celdas.comoEtiqueta());
        colEstado.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEstado().toString()));
        colEstado.setCellFactory(Celdas.comoEtiqueta());
        colCreador.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCreador()));
        colTecnico.setCellValueFactory(d -> new SimpleStringProperty(vacio(d.getValue().getTecnico())));
        colActivo.setCellValueFactory(d -> new SimpleStringProperty(vacio(d.getValue().getActivoCodigo())));
        colFecha.setCellValueFactory(d -> new SimpleStringProperty(formatear(d.getValue().getFechaCreacion())));
        // Plazo (SLA): rojo si ya venció, naranja si queda poco
        colSla.setCellValueFactory(d -> new SimpleStringProperty(Sla.texto(d.getValue(), LocalDateTime.now())));
        colSla.setCellFactory(columna -> new TableCell<Incidencia, String>() {
            @Override
            protected void updateItem(String texto, boolean vacia) {
                super.updateItem(texto, vacia);
                getStyleClass().removeAll("sla-vencida", "sla-pronto");
                setText(vacia ? null : texto);
                Incidencia fila = vacia || getTableRow() == null ? null : getTableRow().getItem();
                if (fila != null) {
                    LocalDateTime ahora = LocalDateTime.now();
                    if (Sla.vencida(fila, ahora)) {
                        getStyleClass().add("sla-vencida");
                    } else if (Sla.pronto(fila, ahora)) {
                        getStyleClass().add("sla-pronto");
                    }
                }
            }
        });
        colSla.setComparator((a, b) -> a.compareTo(b));

        filtradas = new FilteredList<>(datos, i -> true);
        SortedList<Incidencia> ordenadas = new SortedList<>(filtradas);
        ordenadas.comparatorProperty().bind(tabla.comparatorProperty());
        tabla.setItems(ordenadas);

        txtBuscar.textProperty().addListener((obs, anterior, texto) -> aplicarFiltro());
        String buscado = com.shield.utils.BusquedaGlobal.consumir();
        if (buscado != null) {
            txtBuscar.setText(buscado);
        }
        chkAbiertas.selectedProperty().addListener((obs, anterior, marcado) -> aplicarFiltro());

        // Solo el personal técnico ve estas opciones
        mostrar(btnAsignar, gestor);
        mostrar(btnReabrir, gestor);
        mostrar(btnPrioridad, gestor);

        tabla.getSelectionModel().selectedItemProperty()
                .addListener((obs, anterior, actual) -> actualizarBotones(actual));
        actualizarBotones(null);

        cargar();
    }

    private void cargar() {
        try {
            datos.setAll(service.listar());
        } catch (ServiceException e) {
            mostrarMensaje(e.getMessage());
        }
    }

    private void aplicarFiltro() {
        String t = txtBuscar.getText() == null ? "" : txtBuscar.getText().trim().toLowerCase();
        boolean soloAbiertas = chkAbiertas.isSelected();
        filtradas.setPredicate(i -> {
            if (soloAbiertas && !abierta(i)) {
                return false;
            }
            return t.isEmpty()
                    || String.valueOf(i.getId()).equals(t)
                    || i.getTitulo().toLowerCase().contains(t)
                    || i.getTipo().toString().toLowerCase().contains(t)
                    || i.getPrioridad().toString().toLowerCase().contains(t)
                    || i.getEstado().toString().toLowerCase().contains(t)
                    || vacio(i.getCreador()).toLowerCase().contains(t)
                    || vacio(i.getTecnico()).toLowerCase().contains(t)
                    || vacio(i.getActivoCodigo()).toLowerCase().contains(t);
        });
    }

    /**
     * Los botones se activan según el estado de la incidencia y lo que el usuario
     * puede hacer.
     */
    private void actualizarBotones(Incidencia i) {
        boolean hay = i != null;
        btnDetalle.setDisable(!hay);
        btnMensajes.setDisable(!hay);
        btnAsignar.setDisable(!hay || !service.puedeAsignar(i));

        Optional<EstadoIncidencia> siguiente = hay ? service.siguiente(i) : Optional.empty();
        btnAvanzar.setText(textoAvanzar(i));
        btnAvanzar.setDisable(siguiente.isEmpty() || !service.puedeCambiarEstado(i, siguiente.get()));

        btnReabrir.setDisable(!hay || i.getEstado() != EstadoIncidencia.RESUELTA
                || !service.puedeCambiarEstado(i, EstadoIncidencia.INVESTIGANDO));
        btnPrioridad.setDisable(!hay || i.getEstado() == EstadoIncidencia.CERRADA);
    }

    private String textoAvanzar(Incidencia i) {
        if (i == null) {
            return "Avanzar";
        }
        switch (i.getEstado()) {
            case ASIGNADA:
                return "Iniciar investigación";
            case INVESTIGANDO:
                return "Marcar resuelta";
            case RESUELTA:
                return "Cerrar";
            default:
                return "Avanzar";
        }
    }

    // ---------- Nueva incidencia ----------

    @FXML
    private void onNueva() {
        TextField txtTitulo = new TextField();
        txtTitulo.setPromptText("Resumen del problema");
        TextArea txtDescripcion = new TextArea();
        txtDescripcion.setPromptText("¿Qué ha pasado? ¿Desde cuándo? ¿Qué estabas haciendo?");
        txtDescripcion.setWrapText(true);
        txtDescripcion.setPrefRowCount(5);

        ComboBox<TipoIncidencia> cmbTipo = new ComboBox<>(FXCollections.observableArrayList(TipoIncidencia.values()));
        cmbTipo.setValue(TipoIncidencia.TECNICA);

        // Un empleado no puede marcar una incidencia como CRITICA
        List<Prioridad> prioridades = new ArrayList<>(List.of(Prioridad.values()));
        if (!gestor) {
            prioridades.remove(Prioridad.CRITICA);
        }
        ComboBox<Prioridad> cmbPrioridad = new ComboBox<>(FXCollections.observableArrayList(prioridades));
        cmbPrioridad.setValue(Prioridad.MEDIA);

        Activo ninguno = new Activo();
        ninguno.setId(0);
        List<Activo> equipos = new ArrayList<>();
        equipos.add(ninguno);
        try {
            equipos.addAll(service.activosParaIncidencia());
        } catch (ServiceException e) {
            mostrarMensaje(e.getMessage());
        }
        ComboBox<Activo> cmbActivo = new ComboBox<>(FXCollections.observableArrayList(equipos));
        cmbActivo.setValue(ninguno);
        cmbActivo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Activo a) {
                if (a == null || a.getId() == 0) {
                    return "— Sin equipo —";
                }
                return a.getCodigo() + " · " + a.getTipo();
            }

            @Override
            public Activo fromString(String texto) {
                return null;
            }
        });

        Label lblError = crearEtiquetaError();

        GridPane grid = crearGrid();
        txtTitulo.setPrefWidth(340);
        txtDescripcion.setPrefWidth(340);
        grid.addRow(0, new Label("Título"), txtTitulo);
        grid.addRow(1, new Label("Descripción"), txtDescripcion);
        grid.addRow(2, new Label("Tipo"), cmbTipo);
        grid.addRow(3, new Label("Prioridad"), cmbPrioridad);
        grid.addRow(4, new Label("Equipo"), cmbActivo);

        Dialog<ButtonType> dialog = crearDialogo("Nueva incidencia", "Crear", grid, lblError);
        Button ok = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        ok.addEventFilter(ActionEvent.ACTION, ev -> {
            Activo elegido = cmbActivo.getValue();
            Integer activoId = (elegido == null || elegido.getId() == 0) ? null : elegido.getId();
            try {
                service.crear(txtTitulo.getText(), txtDescripcion.getText(),
                        cmbTipo.getValue(), cmbPrioridad.getValue(), activoId);
            } catch (ServiceException e) {
                lblError.setText(e.getMessage());
                ev.consume();
            }
        });

        dialog.showAndWait().ifPresent(r -> {
            if (r == ButtonType.OK) {
                cargar();
                mostrarMensaje("Incidencia creada correctamente");
            }
        });
    }

    // ---------- Detalle ----------

    @FXML
    private void onMensajes() {
        Incidencia sel = tabla.getSelectionModel().getSelectedItem();
        if (sel != null) {
            com.shield.utils.DialogoComentarios.mostrar(sel);
        }
    }

    @FXML
    private void onDetalle() {
        Incidencia sel = tabla.getSelectionModel().getSelectedItem();
        if (sel == null) {
            return;
        }

        GridPane grid = crearGrid();
        grid.addRow(0, new Label("Título"), new Label(sel.getTitulo()));
        grid.addRow(1, new Label("Tipo"), new Label(sel.getTipo().toString()));
        grid.addRow(2, new Label("Prioridad"), new Label(sel.getPrioridad().toString()));
        grid.addRow(3, new Label("Estado"), new Label(sel.getEstado().toString()));
        grid.addRow(4, new Label("Creada por"), new Label(sel.getCreador()));
        grid.addRow(5, new Label("Técnico"), new Label(vacio(sel.getTecnico()).isEmpty()
                ? "Sin asignar"
                : sel.getTecnico()));
        grid.addRow(6, new Label("Equipo"), new Label(vacio(sel.getActivoCodigo()).isEmpty()
                ? "—"
                : sel.getActivoCodigo()));
        grid.addRow(7, new Label("Creada"), new Label(formatear(sel.getFechaCreacion())));
        grid.addRow(8, new Label("Resuelta"), new Label(sel.getFechaResolucion() == null
                ? "—"
                : formatear(sel.getFechaResolucion())));

        TextArea txtDescripcion = new TextArea(vacio(sel.getDescripcion()));
        txtDescripcion.setEditable(false);
        txtDescripcion.setWrapText(true);
        txtDescripcion.setPrefRowCount(6);
        txtDescripcion.setPrefWidth(420);

        VBox contenido = new VBox(10, grid, new Label("Descripción"), txtDescripcion);
        contenido.setPadding(new Insets(10));

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Incidencia #" + sel.getId());
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setContent(contenido);
        dialog.showAndWait();
    }

    // ---------- Asignar ----------

    @FXML
    private void onAsignar() {
        Incidencia sel = tabla.getSelectionModel().getSelectedItem();
        Usuario actor = SesionActual.getUsuario();
        if (sel == null || actor == null) {
            return;
        }

        // Un técnico solo puede quedarse con la incidencia; el administrador elige a
        // quién
        if (actor.getRol() == Rol.TECNICO) {
            if (Dialogos.confirmar("Asignarme la incidencia", "¿Quedarte con esta incidencia?",
                    "¿Quieres encargarte de la incidencia #" + sel.getId() + "?", "Asignármela", false)) {
                ejecutarAsignacion(sel.getId(), actor.getId());
            }
            return;
        }

        List<Usuario> tecnicos;
        try {
            tecnicos = service.tecnicos();
        } catch (ServiceException e) {
            mostrarMensaje(e.getMessage());
            return;
        }

        ComboBox<Usuario> cmbTecnico = new ComboBox<>(FXCollections.observableArrayList(tecnicos));
        cmbTecnico.setPrefWidth(260);
        cmbTecnico.setConverter(new StringConverter<>() {
            @Override
            public String toString(Usuario u) {
                return u == null ? "" : u.getNombre() + " (" + u.getUsername() + ")";
            }

            @Override
            public Usuario fromString(String texto) {
                return null;
            }
        });

        Label lblError = crearEtiquetaError();
        GridPane grid = crearGrid();
        grid.addRow(0, new Label("Incidencia"), new Label("#" + sel.getId() + " · " + sel.getTitulo()));
        if (!vacio(sel.getTecnico()).isEmpty()) {
            grid.addRow(1, new Label("Ahora en"), new Label(sel.getTecnico()));
        }
        grid.addRow(2, new Label("Técnico"), cmbTecnico);

        Dialog<ButtonType> dialog = crearDialogo("Asignar incidencia", "Asignar", grid, lblError);
        Button ok = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        ok.addEventFilter(ActionEvent.ACTION, ev -> {
            Usuario elegido = cmbTecnico.getValue();
            if (elegido == null) {
                lblError.setText("Selecciona un técnico");
                ev.consume();
                return;
            }
            try {
                service.asignar(sel.getId(), elegido.getId());
            } catch (ServiceException e) {
                lblError.setText(e.getMessage());
                ev.consume();
            }
        });

        dialog.showAndWait().ifPresent(r -> {
            if (r == ButtonType.OK) {
                cargar();
                mostrarMensaje("Incidencia asignada");
            }
        });
    }

    private void ejecutarAsignacion(int incidenciaId, int tecnicoId) {
        try {
            service.asignar(incidenciaId, tecnicoId);
            cargar();
            mostrarMensaje("Incidencia asignada");
        } catch (ServiceException e) {
            mostrarMensaje(e.getMessage());
        }
    }

    // ---------- Avanzar y reabrir ----------

    @FXML
    private void onAvanzar() {
        Incidencia sel = tabla.getSelectionModel().getSelectedItem();
        if (sel == null) {
            return;
        }
        Optional<EstadoIncidencia> siguiente = service.siguiente(sel);
        if (siguiente.isEmpty()) {
            return;
        }

        EstadoIncidencia nuevo = siguiente.get();
        if (nuevo == EstadoIncidencia.CERRADA && !confirmarCierre(sel)) {
            return;
        }
        cambiarEstado(sel, nuevo);
    }

    @FXML
    private void onReabrir() {
        Incidencia sel = tabla.getSelectionModel().getSelectedItem();
        if (sel != null) {
            cambiarEstado(sel, EstadoIncidencia.INVESTIGANDO);
        }
    }

    private void cambiarEstado(Incidencia inc, EstadoIncidencia nuevo) {
        try {
            service.cambiarEstado(inc.getId(), nuevo);
            cargar();
            mostrarMensaje("Incidencia #" + inc.getId() + " → " + nuevo);
        } catch (ServiceException e) {
            mostrarMensaje(e.getMessage());
        }
    }

    private boolean confirmarCierre(Incidencia inc) {
        return Dialogos.confirmar("Cerrar incidencia", "¿Cerrar la incidencia #" + inc.getId() + "?",
                "Una incidencia cerrada ya no se puede modificar ni reabrir.", "Cerrar incidencia", true);
    }

    // ---------- Prioridad ----------

    @FXML
    private void onPrioridad() {
        Incidencia sel = tabla.getSelectionModel().getSelectedItem();
        if (sel == null) {
            return;
        }

        ChoiceDialog<Prioridad> dialogo = new ChoiceDialog<>(sel.getPrioridad(), Prioridad.values());
        dialogo.setTitle("Cambiar prioridad");
        dialogo.setHeaderText("Incidencia #" + sel.getId() + " · prioridad actual: " + sel.getPrioridad());
        dialogo.setContentText("Nueva prioridad:");

        dialogo.showAndWait().ifPresent(nueva -> {
            if (nueva == sel.getPrioridad()) {
                return;
            }
            try {
                service.cambiarPrioridad(sel.getId(), nueva);
                cargar();
                mostrarMensaje("Prioridad actualizada a " + nueva);
            } catch (ServiceException e) {
                mostrarMensaje(e.getMessage());
            }
        });
    }

    // ---------- Utilidades de interfaz ----------

    private boolean abierta(Incidencia i) {
        return i.getEstado() == EstadoIncidencia.NUEVA
                || i.getEstado() == EstadoIncidencia.ASIGNADA
                || i.getEstado() == EstadoIncidencia.INVESTIGANDO;
    }

    private GridPane crearGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(10, 0, 0, 0));
        return grid;
    }

    private Label crearEtiquetaError() {
        Label lbl = new Label();
        lbl.setStyle("-fx-text-fill: #dc2626;");
        lbl.setWrapText(true);
        lbl.setMaxWidth(420);
        return lbl;
    }

    private Dialog<ButtonType> crearDialogo(String titulo, String textoOk, GridPane grid, Label lblError) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(titulo);
        Dialogos.preparar(dialog);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.OK)).setText(textoOk);
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL)).setText("Cancelar");

        VBox contenido = new VBox(10, grid, lblError);
        contenido.setPadding(new Insets(10));
        dialog.getDialogPane().setContent(contenido);
        return dialog;
    }

    private void mostrar(Button boton, boolean visible) {
        boton.setVisible(visible);
        boton.setManaged(visible);
    }

    private String formatear(LocalDateTime fecha) {
        return fecha == null ? "" : fecha.format(FORMATO);
    }

    private String vacio(String texto) {
        return texto == null ? "" : texto;
    }

    private void mostrarMensaje(String mensaje) {
        lblMensaje.setText(mensaje);
    }

    @FXML
    private void onExportarCsv() {
        ExportarCsv.exportar(tabla, "incidencias");
    }
}
