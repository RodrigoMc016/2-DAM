package com.shield.services;

import com.shield.utils.Registro;
import com.shield.model.Activo;
import com.shield.model.EstadoIncidencia;
import com.shield.model.Incidencia;
import com.shield.model.Prioridad;
import com.shield.model.Rol;
import com.shield.model.TipoIncidencia;
import com.shield.model.Usuario;
import com.shield.repository.AuditoriaRepository;
import com.shield.repository.IncidenciaRepository;
import com.shield.security.SesionActual;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static com.shield.model.EstadoIncidencia.ASIGNADA;
import static com.shield.model.EstadoIncidencia.CERRADA;
import static com.shield.model.EstadoIncidencia.INVESTIGANDO;
import static com.shield.model.EstadoIncidencia.NUEVA;
import static com.shield.model.EstadoIncidencia.RESUELTA;

public class IncidenciaService {

    private static final String FLUJO_TEXTO = "NUEVA → ASIGNADA → INVESTIGANDO → RESUELTA → CERRADA";

    /** Transiciones permitidas. Una incidencia nunca puede saltarse pasos. */
    private static final Map<EstadoIncidencia, Set<EstadoIncidencia>> FLUJO = Map.of(
            NUEVA, Set.of(ASIGNADA),
            ASIGNADA, Set.of(INVESTIGANDO),
            INVESTIGANDO, Set.of(RESUELTA),
            RESUELTA, Set.of(CERRADA, INVESTIGANDO), // se puede cerrar o reabrir
            CERRADA, Set.of());

    /** Paso "natural" siguiente, el que ofrece el botón Avanzar. */
    private static final Map<EstadoIncidencia, EstadoIncidencia> SIGUIENTE = Map.of(
            ASIGNADA, INVESTIGANDO,
            INVESTIGANDO, RESUELTA,
            RESUELTA, CERRADA);

    private final IncidenciaRepository repo = new IncidenciaRepository();
    private final AuditoriaRepository auditoria = new AuditoriaRepository();

    // ---------- Consultas ----------

    public List<Incidencia> listar() throws ServiceException {
        Usuario actor = exigirSesion();
        try {
            // Un empleado solo ve las incidencias que ha creado él
            return actor.getRol() == Rol.EMPLEADO
                    ? repo.listarPorCreador(actor.getId())
                    : repo.listarTodas();
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    public List<Usuario> tecnicos() throws ServiceException {
        exigirGestor();
        try {
            return repo.listarTecnicos();
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    public List<Activo> activosParaIncidencia() throws ServiceException {
        Usuario actor = exigirSesion();
        try {
            return repo.listarActivosPara(actor.getId(), actor.getRol() != Rol.EMPLEADO);
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    // ---------- Operaciones ----------

    public void crear(String titulo, String descripcion, TipoIncidencia tipo, Prioridad prioridad,
            Integer activoId) throws ServiceException {
        Usuario actor = exigirSesion();

        String t = limpiar(titulo);
        String d = limpiar(descripcion);

        if (t.length() < 5 || t.length() > 150) {
            throw new ServiceException("El título debe tener entre 5 y 150 caracteres");
        }
        if (d.isEmpty() || d.length() > 2000) {
            throw new ServiceException("La descripción es obligatoria (máximo 2000 caracteres)");
        }
        if (tipo == null) {
            throw new ServiceException("Selecciona el tipo de incidencia");
        }
        if (prioridad == null) {
            throw new ServiceException("Selecciona la prioridad");
        }
        if (actor.getRol() == Rol.EMPLEADO && prioridad == Prioridad.CRITICA) {
            throw new ServiceException("Solo el personal técnico puede marcar una incidencia como CRITICA");
        }

        try {
            if (activoId != null) {
                boolean valido = repo.listarActivosPara(actor.getId(), actor.getRol() != Rol.EMPLEADO)
                        .stream().anyMatch(a -> a.getId() == activoId);
                if (!valido) {
                    throw new ServiceException("Ese equipo no se puede asociar a la incidencia");
                }
            }

            Incidencia inc = new Incidencia();
            inc.setTitulo(t);
            inc.setDescripcion(d);
            inc.setTipo(tipo);
            inc.setPrioridad(prioridad);
            inc.setCreadorId(actor.getId());
            inc.setActivoId(activoId);

            int id = repo.crear(inc);
            auditoria.registrar(actor.getId(), actor.getUsername(), "CREATE_INCIDENT",
                    "id=" + id + ", tipo=" + tipo + ", prioridad=" + prioridad);
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    public void asignar(int incidenciaId, int tecnicoId) throws ServiceException {
        Usuario actor = exigirGestor();

        try {
            Incidencia inc = obtener(actor, incidenciaId);

            if (!estaAbierta(inc)) {
                throw new ServiceException("Una incidencia resuelta o cerrada no se puede reasignar");
            }
            if (actor.getRol() == Rol.TECNICO) {
                if (tecnicoId != actor.getId()) {
                    throw new ServiceException("Un técnico solo puede asignarse incidencias a sí mismo");
                }
                if (inc.getEstado() != NUEVA) {
                    throw new ServiceException("Solo un administrador puede reasignar una incidencia ya asignada");
                }
            }

            Usuario tecnico = repo.listarTecnicos().stream()
                    .filter(u -> u.getId() == tecnicoId)
                    .findFirst()
                    .orElseThrow(() -> new ServiceException("El técnico no existe o su cuenta está desactivada"));

            EstadoIncidencia nuevo = inc.getEstado() == NUEVA ? ASIGNADA : inc.getEstado();
            repo.asignarTecnico(incidenciaId, tecnicoId, inc.getEstado(), nuevo);
            auditoria.registrar(actor.getId(), actor.getUsername(), "ASSIGN_INCIDENT",
                    "id=" + incidenciaId + ", tecnico=" + tecnico.getUsername());
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    public void cambiarEstado(int incidenciaId, EstadoIncidencia nuevo) throws ServiceException {
        Usuario actor = exigirSesion();

        try {
            Incidencia inc = obtener(actor, incidenciaId);
            comprobarCambioEstado(actor, inc, nuevo);

            repo.cambiarEstado(incidenciaId, inc.getEstado(), nuevo);
            auditoria.registrar(actor.getId(), actor.getUsername(), "INCIDENT_STATUS",
                    "id=" + incidenciaId + ", " + inc.getEstado() + " -> " + nuevo);
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    public void cambiarPrioridad(int incidenciaId, Prioridad nueva) throws ServiceException {
        Usuario actor = exigirGestor();

        if (nueva == null) {
            throw new ServiceException("Selecciona la prioridad");
        }

        try {
            Incidencia inc = obtener(actor, incidenciaId);
            if (inc.getEstado() == CERRADA) {
                throw new ServiceException("Una incidencia cerrada no se puede modificar");
            }
            repo.cambiarPrioridad(incidenciaId, nueva);
            auditoria.registrar(actor.getId(), actor.getUsername(), "CHANGE_INCIDENT_PRIORITY",
                    "id=" + incidenciaId + ", " + inc.getPrioridad() + " -> " + nueva);
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    // ---------- Para que la pantalla sepa qué botones activar ----------

    public Optional<EstadoIncidencia> siguiente(Incidencia inc) {
        return Optional.ofNullable(SIGUIENTE.get(inc.getEstado()));
    }

    public boolean puedeCambiarEstado(Incidencia inc, EstadoIncidencia nuevo) {
        Usuario actor = SesionActual.getUsuario();
        if (actor == null) {
            return false;
        }
        try {
            comprobarCambioEstado(actor, inc, nuevo);
            return true;
        } catch (ServiceException e) {
            return false;
        }
    }

    public boolean puedeAsignar(Incidencia inc) {
        Usuario actor = SesionActual.getUsuario();
        if (actor == null || !estaAbierta(inc)) {
            return false;
        }
        if (actor.getRol() == Rol.ADMIN) {
            return true;
        }
        return actor.getRol() == Rol.TECNICO && inc.getEstado() == NUEVA;
    }

    // ---------- Reglas de negocio ----------

    private void comprobarCambioEstado(Usuario actor, Incidencia inc, EstadoIncidencia nuevo)
            throws ServiceException {
        if (actor.getRol() == Rol.EMPLEADO && inc.getCreadorId() != actor.getId()) {
            throw new ServiceException("No tienes acceso a esta incidencia");
        }
        if (nuevo == ASIGNADA) {
            throw new ServiceException("Para pasar a ASIGNADA hay que asignar un técnico");
        }
        if (!FLUJO.get(inc.getEstado()).contains(nuevo)) {
            throw new ServiceException("No se puede pasar de " + inc.getEstado() + " a " + nuevo
                    + ". El flujo es: " + FLUJO_TEXTO);
        }

        boolean esAdmin = actor.getRol() == Rol.ADMIN;

        if (nuevo == CERRADA) {
            boolean esCreador = inc.getCreadorId() == actor.getId();
            if (!esAdmin && !esCreador) {
                throw new ServiceException("Solo un administrador o quien creó la incidencia puede cerrarla");
            }
        } else {
            boolean esTecnicoAsignado = actor.getRol() == Rol.TECNICO
                    && inc.getTecnicoId() != null && inc.getTecnicoId() == actor.getId();
            if (!esAdmin && !esTecnicoAsignado) {
                throw new ServiceException("Solo el técnico asignado o un administrador puede hacerlo");
            }
        }
    }

    private boolean estaAbierta(Incidencia inc) {
        return inc.getEstado() == NUEVA || inc.getEstado() == ASIGNADA || inc.getEstado() == INVESTIGANDO;
    }

    private Incidencia obtener(Usuario actor, int id) throws ServiceException, SQLException {
        Incidencia inc = repo.buscarPorId(id)
                .orElseThrow(() -> new ServiceException("La incidencia ya no existe"));
        if (actor.getRol() == Rol.EMPLEADO && inc.getCreadorId() != actor.getId()) {
            throw new ServiceException("No tienes acceso a esta incidencia");
        }
        return inc;
    }

    // ---------- Permisos y utilidades ----------

    private Usuario exigirSesion() throws ServiceException {
        if (!SesionActual.haySesion()) {
            throw new ServiceException("Debes iniciar sesión");
        }
        return SesionActual.getUsuario();
    }

    private Usuario exigirGestor() throws ServiceException {
        Usuario actor = exigirSesion();
        if (actor.getRol() != Rol.ADMIN && actor.getRol() != Rol.TECNICO) {
            throw new ServiceException("No tienes permisos para esta operación");
        }
        return actor;
    }

    private String limpiar(String texto) {
        return texto == null ? "" : texto.trim();
    }

    private ServiceException errorBd(SQLException e) {
        Registro.error(e);
        return new ServiceException("Error de base de datos");
    }
}