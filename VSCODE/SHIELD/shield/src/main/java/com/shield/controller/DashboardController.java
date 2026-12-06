package com.shield.controller;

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
import com.shield.utils.Celdas;
import com.shield.utils.Graficos;
import com.shield.utils.Navegador;
import com.shield.utils.Segundoplano;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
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

    private Timeline avisosChat;
    private boolean comprobandoChat;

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
        mostrar(cardUsuarios, admin);
        if (!admin && !tecnico) {
            lblTituloIncidencias.setText("MIS INCIDENCIAS ABIERTAS");
            lblTituloRecientes.setText("Mis incidencias abiertas");
        }

        marcarActivo(btnInicio);
        cargarInicio();

        // Aviso de mensajes sin leer en el botón "Chat" (cada 5 segundos)
        avisosChat = new Timeline(new KeyFrame(Duration.seconds(5), e -> comprobarChat()));
        avisosChat.setCycleCount(Timeline.INDEFINITE);
        avisosChat.play();
        comprobarChat();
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
        if (avisosChat != null) {
            avisosChat.stop();
        }
        contenido.getChildren().clear(); // detiene también el refresco del chat si estaba abierto
        presencia.desconectar();         // deja de aparecer "En línea" al momento
        auth.cerrarSesion();             // registra LOGOUT en auditoría y borra la sesión
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        Navegador.ir(stage, "Login.fxml", "Shield - Iniciar sesión", 900, 600);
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
            e.printStackTrace();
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
            List<Incidencia> abiertas = incidencias.listar().stream()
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
        titulo.setMaxWidth(234);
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
