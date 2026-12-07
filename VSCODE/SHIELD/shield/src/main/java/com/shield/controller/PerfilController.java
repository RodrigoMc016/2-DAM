package com.shield.controller;

import com.shield.model.MiEquipo;
import com.shield.model.Usuario;
import com.shield.security.SesionActual;
import com.shield.services.PerfilService;
import com.shield.services.ServiceException;
import com.shield.utils.Celdas;
import com.shield.utils.DialogoDosPasos;
import com.shield.utils.Dialogos;
import com.shield.utils.Notificacion;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class PerfilController {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private Label lblAvatar;
    @FXML private Label lblNombre;
    @FXML private Label lblRol;
    @FXML private Label lblDatos;
    @FXML private TableView<MiEquipo> tablaEquipos;
    @FXML private TableColumn<MiEquipo, String> colCodigo;
    @FXML private TableColumn<MiEquipo, String> colTipo;
    @FXML private TableColumn<MiEquipo, String> colModelo;
    @FXML private TableColumn<MiEquipo, String> colSerie;
    @FXML private TableColumn<MiEquipo, String> colDesde;
    @FXML private PasswordField txtActual;
    @FXML private PasswordField txtNueva;
    @FXML private PasswordField txtRepetida;
    @FXML private Label lblMensaje;
    @FXML private Label lblDosPasos;
    @FXML private Button btnDosPasos;

    private final PerfilService service = new PerfilService();

    @FXML
    public void initialize() {
        Usuario u = SesionActual.getUsuario();
        if (u == null) {
            return;
        }
        lblAvatar.setText(Celdas.iniciales(u.getNombre()));
        lblAvatar.getStyleClass().add(Celdas.claseAvatar(u.getId()));
        lblNombre.setText(u.getNombre());
        lblRol.setText(Celdas.texto(u.getRol().name()));
        lblRol.getStyleClass().add("etiqueta-" + u.getRol().name().toLowerCase());
        String correo = u.getEmail() == null || u.getEmail().isBlank() ? "sin correo" : u.getEmail();
        lblDatos.setText("@" + u.getUsername() + "  ·  " + correo);

        colCodigo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().codigo()));
        colTipo.setCellValueFactory(d -> new SimpleStringProperty(Celdas.texto(d.getValue().tipo())));
        colModelo.setCellValueFactory(d -> new SimpleStringProperty(
                (nulo(d.getValue().fabricante()) + " " + nulo(d.getValue().modelo())).trim()));
        colSerie.setCellValueFactory(d -> new SimpleStringProperty(nulo(d.getValue().numeroSerie())));
        colDesde.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().desde() == null ? "" : d.getValue().desde().format(FECHA)));

        actualizarDosPasos();

        try {
            tablaEquipos.getItems().setAll(service.misEquipos());
        } catch (ServiceException e) {
            mensaje(e.getMessage(), true);
        }
    }

    @FXML
    private void onCambiarPassword() {
        try {
            service.cambiarMiPassword(txtActual.getText(), txtNueva.getText(), txtRepetida.getText());
            txtActual.clear();
            txtNueva.clear();
            txtRepetida.clear();
            mensaje("Contraseña actualizada correctamente", false);
        } catch (ServiceException e) {
            mensaje(e.getMessage(), true);
        }
    }

    @FXML
    private void onDosPasos() {
        try {
            if (service.tieneDosPasos()) {
                Optional<String> password = Dialogos.pedir("Desactivar verificación en dos pasos",
                        "Confirma con tu contraseña",
                        "Sin el segundo factor tu cuenta será menos segura. Escribe tu contraseña para desactivarlo.",
                        "Contraseña", true, "Desactivar");
                if (password.isPresent()) {
                    service.desactivarDosPasos(password.get());
                    Notificacion.aviso("Verificación en dos pasos desactivada");
                }
            } else if (DialogoDosPasos.activar(service)) {
                Notificacion.ok("Verificación en dos pasos activada");
            }
            actualizarDosPasos();
        } catch (ServiceException e) {
            mensaje(e.getMessage(), true);
        }
    }

    private void actualizarDosPasos() {
        try {
            boolean activo = service.tieneDosPasos();
            lblDosPasos.setText(activo
                    ? "Activada: al iniciar sesión se pedirá el código de tu aplicación de autenticación."
                    : "Desactivada. Actívala para pedir un código de tu móvil además de la contraseña.");
            btnDosPasos.setText(activo ? "Desactivar" : "Activar verificación en dos pasos");
        } catch (ServiceException e) {
            lblDosPasos.setText(e.getMessage());
        }
    }

    private void mensaje(String texto, boolean error) {
        lblMensaje.setText(texto);
        lblMensaje.setStyle("-fx-text-fill: " + (error ? "#b91c1c" : "#15803d") + "; -fx-font-weight: bold;");
    }

    private String nulo(String s) {
        return s == null ? "" : s;
    }
}
