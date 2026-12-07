package com.shield.controller;

import com.shield.services.AuthException;
import com.shield.services.AuthService;
import com.shield.services.CodigoDosPasosRequerido;
import com.shield.utils.Ajustes;
import com.shield.utils.Dialogos;
import com.shield.utils.Navegador;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.Optional;

public class LoginController {

    @FXML private TextField txtUsuario;
    @FXML private PasswordField txtPassword;
    @FXML private Label lblError;
    @FXML private Button btnLogin;
    @FXML private HBox raiz;
    @FXML private VBox panelMarca;
    @FXML private TextField txtPasswordVisible;
    @FXML private CheckBox chkMostrar;
    @FXML private CheckBox chkRecordar;

    private final AuthService authService = new AuthService();

    @FXML
    private void initialize() {
        // El panel azul ocupa el 42 % de la ventana (entre su mínimo y su máximo)
        panelMarca.prefWidthProperty().bind(raiz.widthProperty().multiply(0.42));

        // "Mostrar contraseña": el campo de texto y el de contraseña comparten el mismo texto
        txtPasswordVisible.textProperty().bindBidirectional(txtPassword.textProperty());
        chkMostrar.selectedProperty().addListener((obs, antes, mostrar) -> {
            txtPasswordVisible.setVisible(mostrar);
            txtPasswordVisible.setManaged(mostrar);
            txtPassword.setVisible(!mostrar);
            txtPassword.setManaged(!mostrar);
            (mostrar ? txtPasswordVisible : txtPassword).requestFocus();
        });

        String recordado = Ajustes.usuarioRecordado();
        if (!recordado.isEmpty()) {
            txtUsuario.setText(recordado);
            chkRecordar.setSelected(true);
            Platform.runLater(txtPassword::requestFocus);
        }
    }

    @FXML
    private void onLogin() {
        ocultarError();
        try {
            try {
                authService.login(txtUsuario.getText(), txtPassword.getText());
            } catch (CodigoDosPasosRequerido dosPasos) {
                // Contraseña correcta, pero la cuenta tiene 2FA: se pide el código de la aplicación
                Optional<String> codigo = Dialogos.pedir("Verificación en dos pasos",
                        "Introduce el código de verificación",
                        "Abre tu aplicación de autenticación y escribe el código de 6 cifras de Shield.",
                        "123456", false, "Verificar");
                if (codigo.isEmpty()) {
                    txtPassword.clear();
                    return;
                }
                authService.login(txtUsuario.getText(), txtPassword.getText(), codigo.get());
            }
            Ajustes.setUsuarioRecordado(chkRecordar.isSelected() ? txtUsuario.getText() : "");
            Stage stage = (Stage) btnLogin.getScene().getWindow();
            Navegador.ir(stage, "Dashboard.fxml", "Shield - Panel de control", 1280, 800);
        } catch (AuthException e) {
            mostrarError(e.getMessage());
            txtPassword.clear();
        } catch (Exception e) {
            e.printStackTrace();
            mostrarError("No se pudo abrir el panel");
        }
    }

    private void mostrarError(String mensaje) {
        lblError.setText(mensaje);
        lblError.setVisible(true);
        lblError.setManaged(true);
    }

    private void ocultarError() {
        lblError.setVisible(false);
        lblError.setManaged(false);
    }
}