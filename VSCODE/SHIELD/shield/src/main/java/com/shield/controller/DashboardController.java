package com.shield.controller;

import com.shield.utils.Registro;
import com.shield.model.EstadoIncidencia;
import com.shield.model.Incidencia;
import com.shield.model.Rol;
import com.shield.model.Usuario;
import com.shield.repository.EstadisticasRepository.Resumen;
import com.shield.security.SesionActual;
import com.shield.services.AlertaService;
import com.shield.services.AuthService;
import com.shield.services.PresenciaService;
import com.shield.services.ChatService;
import com.shield.services.EstadisticasService;
import com.shield.services.IncidenciaService;
import com.shield.services.ServiceException;
import com.shield.utils.Ajustes;
import com.shield.utils.Celdas;
import com.shield.utils.DBConnection;
import com.shield.utils.DialogoAyuda;
import com.shield.utils.Dialogos;
import com.shield.utils.Graficos;
import com.shield.utils.Navegador;
import com.shield.services.Sla;
import com.shield.utils.BusquedaGlobal;
import com.shield.utils.DialogoBusqueda;
import com.shield.utils.Notificacion;
import com.shield.utils.Responsive;
import com.shield.utils.Segundoplano;
import com.shield.utils.Tema;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.input.InputEvent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class DashboardController {

    private static final DateTimeFormatter FECHA =
            DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", Locale.of("es", "ES"));
    private static final int MAX_RECIENTES = 8;

    // Barra superior
    @FXML private Label lblBienvenida;
    @FXML private Label lblFecha;
    @FXML private Label lblAvatar;
    @FXML private Label lblNombre;
    @FXML private Label lblRol;
    @FXML private Label lblUsuario;
    @FXML private Label lblResumen;
    @FXML private StackPane banner;

    // Estructura y menú plegable
    @FXML private BorderPane raiz;
    @FXML private VBox menu;
    @FXML private Label lblLogoTexto;
    @FXML private Label lblMenuGeneral;
    @FXML private HBox tarjetaUsuario;
    @FXML private VBox datosUsuario;
    @FXML private FlowPane panelKpi;
    @FXML private Button btnTema;
    @FXML private Button btnPlegar;
    @FXML private SVGPath iconoTema;
    @FXML private SVGPath iconoPlegar;

    // Menú
    @FXML private Button btnInicio;
    @FXML private Button btnIncidencias;
    @FXML private Button btnChat;
    @FXML private Button btnUsuarios;
    @FXML private Button btnActivos;
    @FXML private Button btnAlertas;
    @FXML private Button btnAuditoria;
    @FXML private Button btnInformes;
    @FXML private Button btnPerfil;
    @FXML private Label lblMenuGestion;
    @FXML private Label lblMenuSeguridad;
    @FXML private Label lblChatBadge;

    // Contenido de inicio
    @FXML private StackPane contenido;
    @FXML private ScrollPane inicio;
    @FXML private VBox cardActivos;
    @FXML private VBox cardAlertas;
    @FXML private VBox cardVencidas;
    @FXML private Label lblVencidas;
    @FXML private VBox cardUsuarios;
    @FXML private Label lblTituloIncidencias;
    @FXML private Label lblActivos;
    @FXML private Label lblIncidencias;
    @FXML private Label lblAlertas;
    @FXML private Label lblUsuarios;
    @FXML private Label lblTituloRecientes;
    @FXML private FlowPane panelRecientes;
    @FXML private FlowPane panelGraficos;
    @FXML private Label lblRecientesVacio;
    @FXML private Label lblSeccion;

    private final EstadisticasService estadisticas = new EstadisticasService();
    private final AlertaService alertas = new AlertaService();
    private final IncidenciaService incidencias = new IncidenciaService();
    private final ChatService chat = new ChatService();
    private final PresenciaService presencia = new PresenciaService();
    private final AuthService auth = new AuthService();

    private static final double ANCHO_MENU_COMPLETO = 1100;
    private static final double ANCHO_MENU_PLEGADO = 68;
    private static final double ANCHO_MENU_ABIERTO = 228;
    private static final String ICONO_LUNA = "M12 3c-4.97 0-9 4.03-9 9s4.03 9 9 9 9-4.03 9-9c0-.46-.04-.92-.1-1.36-.98 1.37-2.58 2.26-4.4 2.26-2.98 0-5.4-2.42-5.4-5.4 0-1.81.89-3.42 2.26-4.4-.44-.06-.9-.1-1.36-.1z";
    private static final String ICONO_SOL = "M12 7c-2.76 0-5 2.24-5 5s2.24 5 5 5 5-2.24 5-5-2.24-5-5-5zM2 13h2c.55 0 1-.45 1-1s-.45-1-1-1H2c-.55 0-1 .45-1 1s.45 1 1 1zm18 0h2c.55 0 1-.45 1-1s-.45-1-1-1h-2c-.55 0-1 .45-1 1s.45 1 1 1zM11 2v2c0 .55.45 1 1 1s1-.45 1-1V2c0-.55-.45-1-1-1s-1 .45-1 1zm0 18v2c0 .55.45 1 1 1s1-.45 1-1v-2c0-.55-.45-1-1-1s-1 .45-1 1zM5.99 4.58a.996.996 0 0 0-1.41 0 .996.996 0 0 0 0 1.41l1.06 1.06c.39.39 1.03.39 1.41 0s.39-1.03 0-1.41L5.99 4.58zm12.37 12.37a.996.996 0 0 0-1.41 0 .996.996 0 0 0 0 1.41l1.06 1.06c.39.39 1.03.39 1.41 0a.996.996 0 0 0 0-1.41l-1.06-1.06zm1.06-10.96a.996.996 0 0 0 0-1.41.996.996 0 0 0-1.41 0l-1.06 1.06c-.39.39-.39 1.03 0 1.41s1.03.39 1.41 0l1.06-1.06zM7.05 18.36a.996.996 0 0 0 0-1.41.996.996 0 0 0-1.41 0l-1.06 1.06c-.39.39-.39 1.03 0 1.41s1.03.39 1.41 0l1.06-1.06z";
    private static final String ICONO_PLEGAR = "M18.41 16.59L13.82 12l4.59-4.59L17 6l-6 6 6 6zM6 6h2v12H6z";
    private static final String ICONO_DESPLEGAR = "M5.59 7.41L10.18 12l-4.59 4.59L7 18l6-6-6-6zM16 6h2v12h-2z";

    private Timeline avisosChat;
    private Timeline avisosAlertas;
    private int ultimaAlertaVista = -1;
    private boolean comprobandoChat;

    // Menú responsive: null = automático según el ancho de la ventana; true/false = elegido con el botón
    private Boolean plegadoForzado;
    private boolean ventanaEstrecha;

    // Atajos de teclado y cierre por inactividad
    private final List<KeyCombination> atajos = new ArrayList<>();
    private Scene escenaConAtajos;
    private Timeline vigilanteInactividad;
    private EventHandler<InputEvent> filtroActividad;
    private long ultimaActividad = System.currentTimeMillis();
    private int minutosInactividad = 15;

    @FXML
    public void initialize() {
        Usuario u = SesionActual.getUsuario();
        if (u == null) {
            return;
        }

        // Banda de bienvenida: las formas decorativas no deben salirse de ella
        Rectangle recorte = new Rectangle();
        recorte.widthProperty().bind(banner.widthProperty());
        recorte.heightProperty().bind(banner.heightProperty());
        banner.setClip(recorte);

        // Cabecera
        lblBienvenida.setText(saludo() + ", " + u.getNombre().trim().split("\\s+")[0]);
        String hoy = LocalDate.now().format(FECHA);
        lblFecha.setText(Character.toUpperCase(hoy.charAt(0)) + hoy.substring(1));
        lblNombre.setText(u.getNombre());
        lblRol.setText(Celdas.texto(u.getRol().name()));
        lblRol.getStyleClass().add("etiqueta-" + u.getRol().name().toLowerCase()); // color según el rol
        lblUsuario.setText("@" + u.getUsername());
        lblAvatar.setText(Celdas.iniciales(u.getNombre()));
        lblAvatar.getStyleClass().add(Celdas.claseAvatar(u.getId()));

        boolean admin = u.getRol() == Rol.ADMIN;
        boolean tecnico = u.getRol() == Rol.TECNICO;

        // El menú se adapta al rol. Esto es solo comodidad visual:
        // los permisos reales se comprueban también en los servicios.
        mostrar(btnUsuarios, admin);
        mostrar(btnActivos, admin || tecnico);
        mostrar(lblMenuGestion, admin || tecnico);
        mostrar(btnAlertas, admin || tecnico);
        mostrar(btnAuditoria, admin);
        mostrar(btnInformes, admin || tecnico);
        mostrar(lblMenuSeguridad, admin || tecnico);

        mostrar(cardActivos, admin || tecnico);
        mostrar(cardAlertas, admin || tecnico);
        mostrar(cardVencidas, admin || tecnico);
        mostrar(cardUsuarios, admin);
        if (!admin && !tecnico) {
            lblTituloIncidencias.setText("MIS INCIDENCIAS ABIERTAS");
            lblTituloRecientes.setText("Mis incidencias abiertas");
        }

        configurarResponsive();
        actualizarTema();
        aplicarMenu();
        raiz.sceneProperty().addListener((obs, antes, escena) -> {
            if (escena != null) {
                alTenerEscena(escena);
            }
        });
        if (raiz.getScene() != null) {
            alTenerEscena(raiz.getScene());
        }

        marcarActivo(btnInicio);
        cargarInicio();

        // Aviso de mensajes sin leer en el botón "Chat" (cada 5 segundos)
        avisosChat = new Timeline(new KeyFrame(Duration.seconds(5), e -> comprobarChat()));
        avisosChat.setCycleCount(Timeline.INDEFINITE);
        avisosChat.play();
        comprobarChat();

        // Aviso flotante cuando llega una alerta grave nueva (solo administrador y técnico)
        if (admin || tecnico) {
            avisosAlertas = new Timeline(new KeyFrame(Duration.seconds(30), e -> comprobarAlertas()));
            avisosAlertas.setCycleCount(Timeline.INDEFINITE);
            avisosAlertas.play();
            comprobarAlertas();
        }
    }

    // ---------- Alertas nuevas ----------

    private void comprobarAlertas() {
        if (!SesionActual.haySesion()) {
            avisosAlertas.stop();
            return;
        }
        Segundoplano.ejecutar(() -> alertas.listar(true), lista -> {
            int mayor = lista.stream().mapToInt(a -> a.id()).max().orElse(0);
            if (ultimaAlertaVista >= 0) {
                long graves = lista.stream()
                        .filter(a -> a.id() > ultimaAlertaVista)
                        .filter(a -> "ALTA".equalsIgnoreCase(a.severidad()) || "CRITICA".equalsIgnoreCase(a.severidad())
                                || "CRÍTICA".equalsIgnoreCase(a.severidad()))
                        .count();
                if (graves > 0) {
                    Notificacion.aviso(graves == 1 ? "Nueva alerta grave pendiente" : graves + " alertas graves nuevas");
                }
            }
            ultimaAlertaVista = Math.max(ultimaAlertaVista, mayor);
        }, error -> { });
    }

    // ---------- Búsqueda global (Ctrl+K) ----------

    private void onBuscar() {
        if (!SesionActual.haySesion()) {
            return;
        }
        boolean personal = SesionActual.tieneRol(Rol.ADMIN) || SesionActual.tieneRol(Rol.TECNICO);
        Segundoplano.ejecutar(() -> {
            List<DialogoBusqueda.Resultado> r = new ArrayList<>();
            for (Incidencia i : incidencias.listar()) {
                r.add(new DialogoBusqueda.Resultado("incidencias", "Incidencia #" + i.getId() + " · " + i.getTitulo(),
                        i.getTitulo()));
            }
            if (personal) {
                for (var a : new com.shield.services.ActivoService().listar()) {
                    r.add(new DialogoBusqueda.Resultado("activos", "Equipo " + a.getCodigo(), a.getCodigo()));
                }
            }
            if (SesionActual.tieneRol(Rol.ADMIN)) {
                for (Usuario u : new com.shield.services.UsuarioService().listar()) {
                    r.add(new DialogoBusqueda.Resultado("usuarios", "Usuario " + u.getUsername() + " · " + u.getNombre(),
                            u.getUsername()));
                }
            }
            return r;
        }, resultados -> DialogoBusqueda.buscar(resultados).ifPresent(r -> {
            BusquedaGlobal.fijar(r.texto());
            switch (r.seccion()) {
                case "activos" -> onActivos();
                case "usuarios" -> onUsuarios();
                default -> onIncidencias();
            }
        }), error -> Notificacion.error("No se pudo preparar la búsqueda"));
    }

    // ---------- Menú ----------

    @FXML
    private void onInicio() {
        marcarActivo(btnInicio);
        contenido.getChildren().setAll(inicio);
        cargarInicio();
    }

    @FXML
    private void onIncidencias() {
        if (!SesionActual.haySesion()) {
            return;
        }
        abrirSeccion(btnIncidencias, "Incidencias.fxml");
    }

    @FXML
    private void onChat() {
        if (!SesionActual.haySesion()) {
            return;
        }
        abrirSeccion(btnChat, "Chat.fxml");
    }

    @FXML
    private void onUsuarios() {
        if (!SesionActual.tieneRol(Rol.ADMIN)) {
            return;
        }
        abrirSeccion(btnUsuarios, "Usuarios.fxml");
    }

    @FXML
    private void onActivos() {
        if (!SesionActual.tieneRol(Rol.ADMIN) && !SesionActual.tieneRol(Rol.TECNICO)) {
            return;
        }
        abrirSeccion(btnActivos, "Activos.fxml");
    }

    @FXML
    private void onAlertas() {
        if (!SesionActual.tieneRol(Rol.ADMIN) && !SesionActual.tieneRol(Rol.TECNICO)) {
            return;
        }
        abrirSeccion(btnAlertas, "Alertas.fxml");
    }

    @FXML
    private void onAuditoria() {
        if (!SesionActual.tieneRol(Rol.ADMIN)) {
            return;
        }
        abrirSeccion(btnAuditoria, "Auditoria.fxml");
    }

    @FXML
    private void onInformes() {
        if (!SesionActual.tieneRol(Rol.ADMIN) && !SesionActual.tieneRol(Rol.TECNICO)) {
            return;
        }
        abrirSeccion(btnInformes, "Informes.fxml");
    }

    @FXML
    private void onPerfil() {
        if (!SesionActual.haySesion()) {
            return;
        }
        abrirSeccion(btnPerfil, "Perfil.fxml");
    }

    @FXML
    private void onLogout(ActionEvent event) throws Exception {
        if (!Dialogos.confirmar("Cerrar sesión", "¿Quieres cerrar la sesión?",
                "Volverás a la pantalla de inicio de sesión.", "Cerrar sesión", false)) {
            return;
        }
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        cerrarSesion(stage);
    }

    private void cerrarSesion(Stage stage) throws IOException {
        detenerVigilancia();
        if (avisosAlertas != null) {
            avisosAlertas.stop();
        }
        if (avisosChat != null) {
            avisosChat.stop();
        }
        contenido.getChildren().clear(); // detiene también el refresco del chat si estaba abierto
        presencia.desconectar();         // deja de aparecer "En línea" al momento
        auth.cerrarSesion();             // registra LOGOUT en auditoría y borra la sesión
        Navegador.ir(stage, "Login.fxml", "Shield - Iniciar sesión", 960, 620);
    }

    @FXML
    private void onTema() {
        Tema.alternar(raiz.getScene());
        actualizarTema();
        aplicarMenu();
        Notificacion.info(Ajustes.temaOscuro() ? "Tema oscuro activado" : "Tema claro activado");
    }

    @FXML
    private void onPlegar() {
        plegadoForzado = !menuPlegado();
        aplicarMenu();
    }

    private void actualizarTema() {
        boolean oscuro = Ajustes.temaOscuro();
        btnTema.setText(oscuro ? "Tema claro" : "Tema oscuro");
        iconoTema.setContent(oscuro ? ICONO_SOL : ICONO_LUNA);
    }

    // ---------- Adaptación al tamaño de la ventana ----------

    private void configurarResponsive() {
        // Las tarjetas se reparten todo el ancho disponible en vez de quedarse con un tamaño fijo
        Responsive.repartir(panelKpi, 190, true);
        Responsive.filaOColumna(panelGraficos, 370);  // en fila si caben, en columna si la ventana es estrecha
        Responsive.repartir(panelRecientes, 262, false);

        // Con la ventana estrecha el menú se pliega solo y muestra únicamente los iconos
        raiz.widthProperty().addListener((obs, antes, ahora) -> {
            boolean estrecha = ahora.doubleValue() > 0 && ahora.doubleValue() < ANCHO_MENU_COMPLETO;
            if (estrecha != ventanaEstrecha) {
                ventanaEstrecha = estrecha;
                plegadoForzado = null;
                aplicarMenu();
            }
        });
    }

    private boolean menuPlegado() {
        return plegadoForzado != null ? plegadoForzado : ventanaEstrecha;
    }

    private void aplicarMenu() {
        boolean plegado = menuPlegado();
        double ancho = plegado ? ANCHO_MENU_PLEGADO : ANCHO_MENU_ABIERTO;
        menu.setPrefWidth(ancho);
        menu.setMinWidth(ancho);
        menu.setMaxWidth(ancho);
        menu.setPadding(plegado ? new Insets(22, 10, 18, 10) : new Insets(22, 14, 18, 14));
        menu.getStyleClass().remove("compacto");
        if (plegado) {
            menu.getStyleClass().add("compacto");
        }
        mostrar(lblLogoTexto, !plegado);
        mostrar(datosUsuario, !plegado);
        tarjetaUsuario.setAlignment(plegado ? Pos.CENTER : Pos.CENTER_LEFT);

        for (Node n : menu.lookupAll(".menu-seccion")) {
            if (n instanceof Label) {
                Label etiqueta = (Label) n;
                if (!etiqueta.getProperties().containsKey("textoOriginal")) {
                    etiqueta.getProperties().put("textoOriginal", etiqueta.getText());
                }
                etiqueta.setText(plegado ? "" : (String) etiqueta.getProperties().get("textoOriginal"));
            }
        }

        btnPlegar.setText(plegado ? "Mostrar menú" : "Ocultar menú");
        iconoPlegar.setContent(plegado ? ICONO_DESPLEGAR : ICONO_PLEGAR);
        for (Node n : menu.lookupAll(".menu-boton")) {
            if (n instanceof Button) {
                Button b = (Button) n;
                b.setContentDisplay(plegado ? ContentDisplay.GRAPHIC_ONLY : ContentDisplay.LEFT);
                b.setTooltip(plegado ? new Tooltip(b.getText()) : null);
            }
        }
    }

    // ---------- Atajos de teclado e inactividad ----------

    private void alTenerEscena(Scene escena) {
        detenerVigilancia();
        escenaConAtajos = escena;

        atajo(KeyCode.DIGIT1, this::onInicio, true);
        atajo(KeyCode.DIGIT2, this::onIncidencias, true);
        atajo(KeyCode.DIGIT3, this::onChat, true);
        atajo(KeyCode.DIGIT4, this::onUsuarios, true);
        atajo(KeyCode.DIGIT5, this::onActivos, true);
        atajo(KeyCode.DIGIT6, this::onAlertas, true);
        atajo(KeyCode.DIGIT7, this::onAuditoria, true);
        atajo(KeyCode.DIGIT8, this::onInformes, true);
        atajo(KeyCode.DIGIT9, this::onPerfil, true);
        atajo(KeyCode.T, this::onTema, true);
        atajo(KeyCode.B, this::onPlegar, true);
        atajo(KeyCode.K, this::onBuscar, true);
        atajo(KeyCode.F1, DialogoAyuda::mostrar, false);
        atajo(KeyCode.F5, () -> {
            if (contenido.getChildren().contains(inicio)) {
                cargarInicio();
            }
        }, false);

        // Cierre automático de la sesión tras un rato sin tocar nada (config: sesion.minutos, 0 = nunca)
        try {
            minutosInactividad = Integer.parseInt(DBConnection.propiedad("sesion.minutos", "15").trim());
        } catch (NumberFormatException e) {
            minutosInactividad = 15;
        }
        if (minutosInactividad > 0) {
            ultimaActividad = System.currentTimeMillis();
            filtroActividad = e -> ultimaActividad = System.currentTimeMillis();
            escena.addEventFilter(InputEvent.ANY, filtroActividad);
            vigilanteInactividad = new Timeline(new KeyFrame(Duration.seconds(15), e -> comprobarInactividad()));
            vigilanteInactividad.setCycleCount(Timeline.INDEFINITE);
            vigilanteInactividad.play();
        }
    }

    private void atajo(KeyCode tecla, Runnable accion, boolean conControl) {
        KeyCombination combinacion = conControl
                ? new KeyCodeCombination(tecla, KeyCombination.SHORTCUT_DOWN)
                : new KeyCodeCombination(tecla);
        atajos.add(combinacion);
        escenaConAtajos.getAccelerators().put(combinacion, () -> {
            if (SesionActual.haySesion()) {
                accion.run();
            }
        });
    }

    private void detenerVigilancia() {
        if (escenaConAtajos != null) {
            for (KeyCombination c : atajos) {
                escenaConAtajos.getAccelerators().remove(c);
            }
            if (filtroActividad != null) {
                escenaConAtajos.removeEventFilter(InputEvent.ANY, filtroActividad);
            }
        }
        atajos.clear();
        filtroActividad = null;
        if (vigilanteInactividad != null) {
            vigilanteInactividad.stop();
            vigilanteInactividad = null;
        }
    }

    private void comprobarInactividad() {
        long limite = minutosInactividad * 60_000L;
        if (SesionActual.haySesion() && System.currentTimeMillis() - ultimaActividad > limite) {
            vigilanteInactividad.stop();
            Platform.runLater(this::caducarSesion);
        }
    }

    private void caducarSesion() {
        if (!SesionActual.haySesion() || raiz.getScene() == null) {
            return;
        }
        Stage stage = (Stage) raiz.getScene().getWindow();
        // Si había un cuadro de diálogo abierto, se cierra antes de salir
        for (Window w : new ArrayList<>(Window.getWindows())) {
            if (w != stage && w.isShowing() && w instanceof Stage) {
                w.hide();
            }
        }
        try {
            cerrarSesion(stage);
            Platform.runLater(() -> Dialogos.aviso("Sesión caducada",
                    "Se cerró tu sesión tras " + minutosInactividad + " minutos sin actividad."));
        } catch (IOException e) {
            Registro.error(e);
        }
    }

    private void abrirSeccion(Button boton, String fxml) {
        try {
            URL url = getClass().getResource("/vistas/" + fxml);
            if (url == null) {
                throw new IOException("No se encuentra /vistas/" + fxml);
            }
            Parent vista = FXMLLoader.load(url);
            contenido.getChildren().setAll(vista);
            marcarActivo(boton);
        } catch (IOException e) {
            Registro.error(e);
            onInicio();
            lblSeccion.setText("No se pudo abrir la sección " + boton.getText());
        }
    }

    private void marcarActivo(Button activo) {
        for (Button b : List.of(btnInicio, btnIncidencias, btnChat, btnUsuarios, btnActivos, btnAlertas, btnAuditoria, btnInformes, btnPerfil)) {
            b.getStyleClass().remove("activo");
        }
        activo.getStyleClass().add("activo");
    }

    // ---------- Pantalla de inicio ----------

    private void cargarInicio() {
        lblSeccion.setText("");
        cargarCifras();
        cargarGraficos();
        cargarRecientes();
    }

    /** Rellena las tarjetas con datos reales de la base de datos. */
    private void cargarCifras() {
        try {
            if (SesionActual.tieneRol(Rol.ADMIN) || SesionActual.tieneRol(Rol.TECNICO)) {
                // Antes de contar, se comprueban las reglas para que el número esté al día.
                alertas.evaluarReglas();
            }
            Resumen r = estadisticas.resumen();
            lblActivos.setText(String.valueOf(r.activos()));
            lblIncidencias.setText(String.valueOf(r.incidenciasAbiertas()));
            lblAlertas.setText(String.valueOf(r.alertasPendientes()));
            lblUsuarios.setText(String.valueOf(r.usuariosActivos()));
            lblResumen.setText(resumenDelDia(r));
        } catch (ServiceException e) {
            lblSeccion.setText(e.getMessage());
        }
    }

    /** Gráficos de incidencias (todos los roles) y de alertas (admin y técnico). */
    private void cargarGraficos() {
        panelGraficos.getChildren().clear();
        boolean empleado = SesionActual.tieneRol(Rol.EMPLEADO);
        try {
            panelGraficos.getChildren().add(Graficos.panel(
                    empleado ? "Mis incidencias abiertas" : "Incidencias abiertas",
                    "Por prioridad",
                    Graficos.donut(estadisticas.incidenciasAbiertasPorPrioridad(), "abiertas")));

            panelGraficos.getChildren().add(Graficos.panel(
                    empleado ? "Mis incidencias" : "Incidencias por estado",
                    "Todas, en el orden del flujo de trabajo",
                    Graficos.barras(estadisticas.incidenciasPorEstado())));

            if (!empleado) {
                panelGraficos.getChildren().add(Graficos.panel(
                        "Alertas pendientes",
                        "Abiertas y revisadas, por severidad",
                        Graficos.donut(estadisticas.alertasPendientesPorSeveridad(), "pendientes")));
            }
        } catch (ServiceException e) {
            lblSeccion.setText(e.getMessage());
        }
    }

    /** Tarjetas con las incidencias abiertas más urgentes. */
    private void cargarRecientes() {
        panelRecientes.getChildren().clear();
        try {
            List<Incidencia> todas = incidencias.listar();
            LocalDateTime ahora = LocalDateTime.now();
            lblVencidas.setText(String.valueOf(todas.stream().filter(i -> Sla.vencida(i, ahora)).count()));
            List<Incidencia> abiertas = todas.stream()
                    .filter(i -> i.getEstado() != EstadoIncidencia.RESUELTA && i.getEstado() != EstadoIncidencia.CERRADA)
                    .sorted(Comparator.comparingInt((Incidencia i) -> i.getPrioridad().ordinal()).reversed()
                            .thenComparing(Incidencia::getId, Comparator.reverseOrder()))
                    .limit(MAX_RECIENTES)
                    .toList();
            for (Incidencia i : abiertas) {
                panelRecientes.getChildren().add(tarjetaIncidencia(i));
            }
            mostrar(lblRecientesVacio, abiertas.isEmpty());
        } catch (ServiceException e) {
            lblSeccion.setText(e.getMessage());
        }
    }

    private Node tarjetaIncidencia(Incidencia i) {
        VBox tarjeta = new VBox(8);
        tarjeta.getStyleClass().addAll("ticket", "ticket-" + i.getPrioridad().name().toLowerCase());
        tarjeta.setPrefWidth(262);

        Label id = new Label("#" + i.getId());
        id.getStyleClass().add("ticket-id");
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox cabecera = new HBox(6, Celdas.etiqueta(i.getPrioridad().name()),
                Celdas.etiqueta(i.getEstado().name()), espacio, id);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        Label titulo = new Label(i.getTitulo());
        titulo.getStyleClass().add("ticket-titulo");
        titulo.setWrapText(true);
        titulo.setMinHeight(Region.USE_PREF_SIZE);

        Label equipo = new Label(i.getActivoCodigo() == null ? "Sin equipo asociado" : "Equipo " + i.getActivoCodigo());
        equipo.getStyleClass().add("ticket-meta");

        Label autor = new Label(i.getCreador());
        autor.getStyleClass().add("ticket-autor");
        Label tecnico = new Label(i.getTecnico() == null ? "Sin técnico asignado" : "Técnico: " + i.getTecnico());
        tecnico.getStyleClass().add("ticket-meta");
        HBox pie = new HBox(8, Celdas.avatar(i.getCreadorId(), i.getCreador(), true), new VBox(0, autor, tecnico));
        pie.setAlignment(Pos.CENTER_LEFT);

        tarjeta.getChildren().addAll(cabecera, titulo, equipo, pie);
        if (Sla.vencida(i, LocalDateTime.now())) {
            tarjeta.getStyleClass().add("ticket-vencida");
            Label sla = new Label(Sla.texto(i, LocalDateTime.now()));
            sla.getStyleClass().add("ticket-sla-vencida");
            tarjeta.getChildren().add(sla);
        }
        tarjeta.setOnMouseClicked(e -> onIncidencias());
        return tarjeta;
    }

    // ---------- Cabecera ----------

    /** "Buenos días" hasta las 14:00, "Buenas tardes" hasta las 21:00, después "Buenas noches". */
    private String saludo() {
        int hora = LocalTime.now().getHour();
        if (hora >= 6 && hora < 14) {
            return "Buenos días";
        }
        if (hora >= 14 && hora < 21) {
            return "Buenas tardes";
        }
        return "Buenas noches";
    }

    /** Frase corta bajo el saludo con lo más importante del día. */
    private String resumenDelDia(Resumen r) {
        int inc = r.incidenciasAbiertas();
        boolean empleado = SesionActual.tieneRol(Rol.EMPLEADO);
        if (empleado) {
            return inc == 0 ? "No tienes incidencias abiertas"
                    : "Tienes " + inc + (inc == 1 ? " incidencia abierta" : " incidencias abiertas");
        }
        int al = r.alertasPendientes();
        if (inc == 0 && al == 0) {
            return "Todo en orden: sin incidencias abiertas ni alertas pendientes";
        }
        return inc + (inc == 1 ? " incidencia abierta" : " incidencias abiertas")
                + " · " + al + (al == 1 ? " alerta pendiente" : " alertas pendientes");
    }

    // ---------- Aviso del chat ----------

    private void comprobarChat() {
        if (!SesionActual.haySesion()) {
            avisosChat.stop();
            return;
        }
        if (comprobandoChat) {
            return;
        }
        comprobandoChat = true;
        Segundoplano.ejecutar(() -> {
            // "Sigo conectado": mantiene el estado En línea mientras la app está abierta
            try {
                presencia.latido();
            } catch (ServiceException e) {
                // sin presencia el chat sigue funcionando; el error ya sale por consola
            }
            return chat.totalNoLeidos();
        }, n -> {
            comprobandoChat = false;
            lblChatBadge.setText(n > 99 ? "99+" : String.valueOf(n));
            mostrar(lblChatBadge, n > 0);
        }, error -> {
            comprobandoChat = false;
            mostrar(lblChatBadge, false);
        });
    }

    private void mostrar(Node nodo, boolean visible) {
        nodo.setVisible(visible);
        nodo.setManaged(visible);
    }
}
