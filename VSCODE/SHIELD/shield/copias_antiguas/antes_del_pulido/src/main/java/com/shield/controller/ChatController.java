package com.shield.controller;

import com.shield.model.Conversacion;
import com.shield.model.MensajeChat;
import com.shield.security.SesionActual;
import com.shield.services.ChatService;
import com.shield.services.ServiceException;
import com.shield.utils.Celdas;
import com.shield.utils.Segundoplano;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Chat en tiempo real. Cada 2 segundos se consultan en segundo plano los mensajes
 * nuevos de la conversación abierta y los contadores de no leídos.
 */
public class ChatController {

    private static final Duration INTERVALO = Duration.seconds(2);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private HBox raiz;
    @FXML private TextField txtFiltro;
    @FXML private ListView<Conversacion> listaConversaciones;
    @FXML private Label lblAvatarChat;
    @FXML private Label lblNombreChat;
    @FXML private Label lblDetalleChat;
    @FXML private Label lblConexion;
    @FXML private ScrollPane scrollMensajes;
    @FXML private VBox cajaMensajes;
    @FXML private TextField txtMensaje;
    @FXML private Button btnEnviar;
    @FXML private Label lblEstado;

    private final ChatService service = new ChatService();
    private final ObservableList<Conversacion> conversaciones = FXCollections.observableArrayList();
    private final Label vacio = new Label();

    private Timeline refresco;
    private int miId;
    private Integer actualId;          // null = canal General
    private boolean hayConversacion;   // false hasta abrir la primera
    private int ultimoId;              // último mensaje pintado
    private int version;               // cambia al cambiar de conversación (descarta respuestas viejas)
    private LocalDate ultimoDia;       // para los separadores "Hoy", "Ayer"...
    private boolean refrescando;
    private boolean actualizandoLista;

    @FXML
    public void initialize() {
        try {
            miId = service.miId();
        } catch (ServiceException e) {
            estado(e.getMessage());
            return;
        }

        FilteredList<Conversacion> filtradas = new FilteredList<>(conversaciones, c -> true);
        listaConversaciones.setItems(filtradas);
        listaConversaciones.setCellFactory(lista -> new CeldaConversacion());
        listaConversaciones.getSelectionModel().selectedItemProperty().addListener((obs, antes, ahora) -> {
            if (!actualizandoLista && ahora != null && !esLaActual(ahora)) {
                abrir(ahora);
            }
        });
        txtFiltro.textProperty().addListener((obs, antes, ahora) -> {
            String f = ahora == null ? "" : ahora.trim().toLowerCase();
            // Al filtrar no se cambia de conversación: solo se oculta/muestra gente de la lista.
            actualizandoLista = true;
            filtradas.setPredicate(c -> f.isEmpty() || c.nombre().toLowerCase().contains(f));
            reseleccionarActual();
            actualizandoLista = false;
        });

        // Límite de longitud del mensaje
        txtMensaje.setTextFormatter(new TextFormatter<String>(cambio ->
                cambio.getControlNewText().length() <= ChatService.MAX_LONGITUD ? cambio : null));
        btnEnviar.disableProperty().bind(txtMensaje.textProperty().isEmpty());

        vacio.getStyleClass().add("chat-vacio");
        cajaMensajes.heightProperty().addListener((obs, antes, ahora) -> scrollMensajes.setVvalue(1.0));

        // Si se sale de la pantalla del chat, se deja de consultar la base de datos.
        raiz.sceneProperty().addListener((obs, antes, ahora) -> {
            if (ahora == null) {
                detener();
            }
        });

        estado("");
        Segundoplano.ejecutar(service::conversaciones, lista -> {
            actualizarLista(lista);
            if (!lista.isEmpty()) {
                listaConversaciones.getSelectionModel().select(lista.get(0)); // abre "General"
            }
        }, this::mostrarError);

        refresco = new Timeline(new KeyFrame(INTERVALO, e -> refrescar()));
        refresco.setCycleCount(Timeline.INDEFINITE);
        refresco.play();
    }

    // ---------- Acciones ----------

    @FXML
    private void onEnviar() {
        String texto = txtMensaje.getText();
        if (!hayConversacion || texto == null || texto.isBlank()) {
            return;
        }
        Integer destino = actualId;
        txtMensaje.clear();
        Segundoplano.ejecutar(() -> {
            service.enviar(destino, texto);
            return true;
        }, ok -> {
            estado("");
            cargarMensajes();
        }, error -> {
            txtMensaje.setText(texto); // no se pierde lo escrito
            mostrarError(error);
        });
    }

    private void abrir(Conversacion c) {
        hayConversacion = true;
        actualId = c.usuarioId();
        version++;
        ultimoId = 0;
        ultimoDia = null;

        lblNombreChat.setText(c.nombre());
        lblDetalleChat.setText(c.esGeneral() ? "Canal de todo el equipo" : Celdas.texto(c.detalle()));
        actualizarConexion(c);
        lblAvatarChat.setText(c.esGeneral() ? "#" : Celdas.iniciales(c.nombre()));
        lblAvatarChat.getStyleClass().setAll("label", "avatar",
                c.esGeneral() ? "avatar-general" : Celdas.claseAvatar(c.usuarioId()));
        txtMensaje.setPromptText(c.esGeneral()
                ? "Escribe un mensaje para todo el equipo..."
                : "Escribe un mensaje a " + c.nombre() + "...");

        vacio.setText("Cargando mensajes...");
        cajaMensajes.getChildren().setAll(vacio);
        listaConversaciones.refresh(); // oculta el contador de la conversación abierta
        txtMensaje.requestFocus();
        cargarMensajes();
    }

    private void cargarMensajes() {
        int v = version;
        Integer otro = actualId;
        int desde = ultimoId;
        Segundoplano.ejecutar(() -> service.mensajes(otro, desde), lista -> {
            if (v == version) {
                pintar(lista);
                if (cajaMensajes.getChildren().size() == 1 && cajaMensajes.getChildren().get(0) == vacio) {
                    vacio.setText("Todavía no hay mensajes. ¡Escribe el primero!");
                }
            }
        }, this::mostrarError);
    }

    /** Se ejecuta cada 2 segundos. */
    private void refrescar() {
        if (!SesionActual.haySesion() || SesionActual.getUsuario().getId() != miId) {
            detener(); // se ha cerrado la sesión
            return;
        }
        if (refrescando) {
            return; // la consulta anterior aún no ha terminado
        }
        refrescando = true;
        int v = version;
        Integer otro = actualId;
        int desde = ultimoId;
        boolean abierta = hayConversacion;
        Segundoplano.ejecutar(() -> new Refresco(
                abierta ? service.mensajes(otro, desde) : List.of(),
                service.conversaciones()), r -> {
            refrescando = false;
            if (v == version) {
                pintar(r.mensajes());
            }
            actualizarLista(r.conversaciones());
            estado("");
        }, error -> {
            refrescando = false;
            mostrarError(error);
        });
    }

    private void detener() {
        if (refresco != null) {
            refresco.stop();
        }
    }

    // ---------- Pintar ----------

    private void pintar(List<MensajeChat> mensajes) {
        for (MensajeChat m : mensajes) {
            if (m.id() <= ultimoId) {
                continue; // ya estaba pintado
            }
            cajaMensajes.getChildren().remove(vacio);
            LocalDate dia = m.fecha().toLocalDate();
            if (!dia.equals(ultimoDia)) {
                cajaMensajes.getChildren().add(separador(dia));
                ultimoDia = dia;
            }
            cajaMensajes.getChildren().add(burbuja(m));
            ultimoId = m.id();
        }
    }

    private Node burbuja(MensajeChat m) {
        boolean mio = m.emisorId() == miId;

        VBox caja = new VBox();
        caja.getStyleClass().addAll("burbuja", mio ? "burbuja-propia" : "burbuja-ajena");
        caja.setMaxWidth(460);

        if (!mio && actualId == null) {
            Label autor = new Label(m.emisorNombre());
            autor.getStyleClass().add("burbuja-autor");
            caja.getChildren().add(autor);
        }

        Label texto = new Label(m.contenido());
        texto.setWrapText(true);
        texto.setMaxWidth(436);
        texto.setMinHeight(Region.USE_PREF_SIZE);

        Label hora = new Label(m.fecha().format(HORA));
        hora.getStyleClass().add("burbuja-hora");
        caja.getChildren().addAll(texto, hora);

        HBox fila = new HBox(8);
        if (mio) {
            fila.setAlignment(Pos.BOTTOM_RIGHT);
            fila.getChildren().add(caja);
        } else {
            fila.setAlignment(Pos.BOTTOM_LEFT);
            fila.getChildren().addAll(Celdas.avatar(m.emisorId(), m.emisorNombre(), true), caja);
        }
        return fila;
    }

    private Node separador(LocalDate dia) {
        LocalDate hoy = LocalDate.now();
        String texto = dia.equals(hoy) ? "Hoy" : dia.equals(hoy.minusDays(1)) ? "Ayer" : dia.format(DIA);
        Label l = new Label(texto);
        l.getStyleClass().add("chat-separador");
        HBox fila = new HBox(l);
        fila.setAlignment(Pos.CENTER);
        return fila;
    }

    // ---------- Lista de conversaciones ----------

    private void actualizarLista(List<Conversacion> nueva) {
        if (nueva.equals(new ArrayList<>(conversaciones))) {
            return; // nada ha cambiado, no se repinta
        }
        actualizandoLista = true;
        conversaciones.setAll(nueva);
        reseleccionarActual();
        actualizandoLista = false;

        // El estado de la conversación abierta puede haber cambiado (se ha conectado / desconectado)
        for (Conversacion c : nueva) {
            if (esLaActual(c)) {
                actualizarConexion(c);
                break;
            }
        }
    }

    /** Texto de la cabecera: "● En línea", "Desconectado · última vez hoy a las 09:41"... */
    private void actualizarConexion(Conversacion c) {
        lblConexion.getStyleClass().removeAll("estado-en-linea", "estado-desconectado");
        if (c.esGeneral()) {
            lblConexion.setText("● " + c.detalle());
            lblConexion.getStyleClass().add("estado-en-linea");
        } else if (c.enLinea()) {
            lblConexion.setText("● En línea");
            lblConexion.getStyleClass().add("estado-en-linea");
        } else {
            lblConexion.setText(c.ultimaConexion() == null
                    ? "Desconectado"
                    : "Desconectado · última vez " + cuando(c.ultimaConexion()));
            lblConexion.getStyleClass().add("estado-desconectado");
        }
    }

    private String cuando(java.time.LocalDateTime fecha) {
        LocalDate dia = fecha.toLocalDate();
        LocalDate hoy = LocalDate.now();
        String hora = fecha.format(HORA);
        if (dia.equals(hoy)) {
            return "hoy a las " + hora;
        }
        if (dia.equals(hoy.minusDays(1))) {
            return "ayer a las " + hora;
        }
        return "el " + dia.format(DIA) + " a las " + hora;
    }

    /** Vuelve a marcar en la lista la conversación abierta (si está visible). */
    private void reseleccionarActual() {
        listaConversaciones.getSelectionModel().clearSelection();
        for (Conversacion c : listaConversaciones.getItems()) {
            if (esLaActual(c)) {
                listaConversaciones.getSelectionModel().select(c);
                return;
            }
        }
    }

    private boolean esLaActual(Conversacion c) {
        return hayConversacion && Objects.equals(c.usuarioId(), actualId);
    }

    private class CeldaConversacion extends ListCell<Conversacion> {
        @Override
        protected void updateItem(Conversacion c, boolean empty) {
            super.updateItem(c, empty);
            setText(null);
            if (empty || c == null) {
                setGraphic(null);
                return;
            }
            // Avatar con un punto verde abajo a la derecha si la persona está en línea
            StackPane avatar = new StackPane(c.esGeneral()
                    ? Celdas.avatarGeneral()
                    : Celdas.avatar(c.usuarioId(), c.nombre(), false));
            avatar.setAlignment(Pos.BOTTOM_RIGHT);
            if (!c.esGeneral() && c.enLinea()) {
                Region punto = new Region();
                punto.getStyleClass().add("punto-en-linea");
                avatar.getChildren().add(punto);
            }

            Label nombre = new Label(c.nombre());
            nombre.getStyleClass().add("conv-nombre");
            Label detalle = new Label(c.esGeneral()
                    ? "Todo el equipo · " + c.detalle()
                    : Celdas.texto(c.detalle()) + (c.enLinea() ? " · En línea" : ""));
            detalle.getStyleClass().add("conv-detalle");
            VBox textos = new VBox(1, nombre, detalle);

            Region espacio = new Region();
            HBox.setHgrow(espacio, Priority.ALWAYS);
            HBox fila = new HBox(10, avatar, textos, espacio);
            fila.setAlignment(Pos.CENTER_LEFT);

            if (c.noLeidos() > 0 && !esLaActual(c)) {
                nombre.getStyleClass().add("no-leido");
                Label n = new Label(c.noLeidos() > 99 ? "99+" : String.valueOf(c.noLeidos()));
                n.getStyleClass().add("contador");
                fila.getChildren().add(n);
            }
            setGraphic(fila);
        }
    }

    // ---------- Mensajes de estado ----------

    private void mostrarError(Throwable e) {
        estado(e instanceof ServiceException ? e.getMessage() : "No se pudo conectar con el chat");
    }

    private void estado(String texto) {
        boolean hay = texto != null && !texto.isEmpty();
        lblEstado.setText(texto);
        lblEstado.setVisible(hay);
        lblEstado.setManaged(hay);
    }

    private record Refresco(List<MensajeChat> mensajes, List<Conversacion> conversaciones) {
    }
}
