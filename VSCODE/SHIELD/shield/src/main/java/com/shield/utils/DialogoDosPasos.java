package com.shield.utils;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.shield.model.Usuario;
import com.shield.security.SesionActual;
import com.shield.security.Totp;
import com.shield.services.PerfilService;
import com.shield.services.ServiceException;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.util.EnumMap;
import java.util.Map;

/** Asistente para activar la verificación en dos pasos: código QR, clave escrita y comprobación. */
public final class DialogoDosPasos {

    private DialogoDosPasos() {
    }

    /** Devuelve true si el usuario ha completado la activación. */
    public static boolean activar(PerfilService service) throws ServiceException {
        Usuario yo = SesionActual.getUsuario();
        String clave = service.nuevaClaveDosPasos();
        String uri = Totp.uri(yo.getUsername(), clave);

        Label paso1 = new Label("1. Abre tu aplicación de autenticación (Google Authenticator, Microsoft "
                + "Authenticator, Aegis...) y escanea este código QR.");
        paso1.setWrapText(true);
        paso1.setMaxWidth(380);

        ImageView qr = new ImageView(crearQr(uri, 200));
        qr.setFitWidth(200);
        qr.setFitHeight(200);

        Label claveTexto = new Label(Totp.agrupar(clave));
        claveTexto.getStyleClass().add("tecla");
        claveTexto.setStyle("-fx-font-size: 13px;");
        Label alternativa = new Label("¿No puedes escanearlo? Escribe esta clave a mano:");
        alternativa.getStyleClass().add("subtitulo");

        Label paso2 = new Label("2. Escribe el código de 6 cifras que muestra la aplicación:");
        paso2.setWrapText(true);
        paso2.setMaxWidth(380);
        TextField txtCodigo = new TextField();
        txtCodigo.setPromptText("123456");
        txtCodigo.setMaxWidth(160);

        Label lblError = new Label();
        lblError.getStyleClass().add("error");
        lblError.setWrapText(true);
        lblError.setMaxWidth(380);

        VBox contenido = new VBox(10, paso1, qr, alternativa, claveTexto, paso2, txtCodigo, lblError);
        contenido.setAlignment(Pos.TOP_CENTER);
        contenido.setPadding(new Insets(6, 8, 0, 8));

        ButtonType activar = new ButtonType("Activar", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Verificación en dos pasos");
        dialogo.setHeaderText("Protege tu cuenta con un segundo factor");
        dialogo.getDialogPane().getButtonTypes().addAll(activar, cancelar);
        dialogo.getDialogPane().setContent(contenido);
        Dialogos.preparar(dialogo);

        // Si el código es incorrecto la ventana no se cierra: se muestra el error y se puede reintentar
        Button botonActivar = (Button) dialogo.getDialogPane().lookupButton(activar);
        botonActivar.addEventFilter(ActionEvent.ACTION, evento -> {
            try {
                service.activarDosPasos(clave, txtCodigo.getText());
            } catch (ServiceException e) {
                lblError.setText(e.getMessage());
                evento.consume();
            }
        });

        Platform.runLater(txtCodigo::requestFocus);
        return dialogo.showAndWait().filter(b -> b == activar).isPresent();
    }

    private static WritableImage crearQr(String texto, int lado) {
        try {
            Map<EncodeHintType, Object> pistas = new EnumMap<>(EncodeHintType.class);
            pistas.put(EncodeHintType.MARGIN, 1);
            BitMatrix matriz = new QRCodeWriter().encode(texto, BarcodeFormat.QR_CODE, lado, lado, pistas);
            WritableImage imagen = new WritableImage(matriz.getWidth(), matriz.getHeight());
            PixelWriter pintor = imagen.getPixelWriter();
            for (int x = 0; x < matriz.getWidth(); x++) {
                for (int y = 0; y < matriz.getHeight(); y++) {
                    pintor.setColor(x, y, matriz.get(x, y) ? Color.BLACK : Color.WHITE);
                }
            }
            return imagen;
        } catch (WriterException e) {
            // sin QR se puede activar igualmente escribiendo la clave a mano
            return new WritableImage(lado, lado);
        }
    }
}
