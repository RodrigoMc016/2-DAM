package com.shield;

import com.shield.security.SesionActual;
import com.shield.services.AuthService;
import com.shield.services.PresenciaService;
import com.shield.utils.Dialogos;
import com.shield.utils.Navegador;
import javafx.application.Application;
import javafx.stage.Stage;

import java.io.IOException;

public class App extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        Dialogos.instalar();
        Navegador.ir(stage, "Login.fxml", "Shield - Iniciar sesión", 960, 620);
    }

    /** Se ejecuta al cerrar la ventana: si había sesión, deja de aparecer "En línea". */
    @Override
    public void stop() {
        if (SesionActual.haySesion()) {
            new PresenciaService().desconectar();
            new AuthService().cerrarSesion();
        }
    }

    public static void main(String[] args) {
        launch();
    }
}