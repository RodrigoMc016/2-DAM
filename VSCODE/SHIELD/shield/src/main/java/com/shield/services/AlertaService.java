package com.shield.services;

import com.shield.utils.Registro;
import com.shield.model.Alerta;
import com.shield.model.Rol;
import com.shield.model.Usuario;
import com.shield.repository.AlertaRepository;
import com.shield.repository.AuditoriaRepository;
import com.shield.security.SesionActual;

import java.sql.SQLException;
import java.util.List;

public class AlertaService {

    // Umbrales de las reglas
    private static final int MAX_LOGINS_FALLIDOS = 5;
    private static final int HORAS_CRITICA = 24;
    private static final int MIN_INCIDENCIAS_EQUIPO = 3;
    private static final int DIAS_EQUIPO = 30;

    private final AlertaRepository repo = new AlertaRepository();
    private final AuditoriaRepository auditoria = new AuditoriaRepository();

    // ---------- Consultas y acciones (ADMIN y TECNICO) ----------

    public List<Alerta> listar(boolean soloPendientes) throws ServiceException {
        exigirPersonal();
        try {
            return repo.listar(soloPendientes);
        } catch (SQLException e) {
            Registro.error(e);
            throw new ServiceException("No se pudieron leer las alertas");
        }
    }

    public void marcarRevisada(Alerta alerta) throws ServiceException {
        cambiarEstado(alerta, "REVISADA");
    }

    public void cerrar(Alerta alerta) throws ServiceException {
        cambiarEstado(alerta, "CERRADA");
    }

    private void cambiarEstado(Alerta alerta, String nuevo) throws ServiceException {
        exigirPersonal();
        if ("CERRADA".equals(alerta.estado())) {
            throw new ServiceException("La alerta ya está cerrada");
        }
        try {
            repo.cambiarEstado(alerta.id(), nuevo);
            Usuario actor = SesionActual.getUsuario();
            auditoria.registrar(actor.getId(), actor.getUsername(), "ALERT_STATUS",
                    "Alerta #" + alerta.id() + " -> " + nuevo);
        } catch (SQLException e) {
            Registro.error(e);
            throw new ServiceException("No se pudo actualizar la alerta");
        }
    }

    // ---------- Reglas de seguridad ----------

    /**
     * Revisa las reglas basadas en el estado actual de la base de datos
     * y crea las alertas que falten. Devuelve cuántas alertas nuevas se han creado.
     */
    public int evaluarReglas() throws ServiceException {
        exigirPersonal();
        int nuevas = 0;
        try {
            for (AlertaRepository.CriticaPendiente c : repo.criticasSinResolver(HORAS_CRITICA)) {
                String desc = "Incidencia crítica #" + c.id() + " sin resolver tras más de "
                        + HORAS_CRITICA + " h: " + c.titulo();
                if (!repo.existe("INCIDENCIA_CRITICA", desc, false)) {
                    repo.crear("INCIDENCIA_CRITICA", desc, "CRITICA", null, c.activoId());
                    nuevas++;
                }
            }
            for (AlertaRepository.EquipoConflictivo e : repo.equiposConflictivos(MIN_INCIDENCIAS_EQUIPO, DIAS_EQUIPO)) {
                String desc = "Equipo " + e.codigo() + " acumula " + e.total()
                        + " incidencias en " + DIAS_EQUIPO + " días";
                if (!repo.existe("EQUIPO_CONFLICTIVO", desc, false)) {
                    repo.crear("EQUIPO_CONFLICTIVO", desc, e.total() >= 5 ? "ALTA" : "MEDIA", null, e.activoId());
                    nuevas++;
                }
            }
        } catch (SQLException e) {
            Registro.error(e);
            throw new ServiceException("No se pudieron evaluar las reglas de alerta");
        }
        return nuevas;
    }

    /**
     * Se llama desde el login cuando falla una contraseña (aún no hay sesión,
     * por eso no comprueba rol). Nunca debe romper el login.
     */
    public void comprobarLoginsFallidos(int usuarioId, String username) {
        try {
            int fallidos = repo.fallidosDesdeUltimoLogin(usuarioId);
            if (fallidos >= MAX_LOGINS_FALLIDOS) {
                String desc = "Al menos " + MAX_LOGINS_FALLIDOS + " intentos de login fallidos seguidos del usuario '"
                        + username + "'";
                if (!repo.existe("LOGIN_FALLIDOS", desc, true)) {
                    repo.crear("LOGIN_FALLIDOS", desc, "ALTA", usuarioId, null);
                }
            }
        } catch (SQLException e) {
            Registro.aviso("No se pudo comprobar la regla de logins fallidos", e);
        }
    }

    private void exigirPersonal() throws ServiceException {
        if (!SesionActual.tieneRol(Rol.ADMIN) && !SesionActual.tieneRol(Rol.TECNICO)) {
            throw new ServiceException("No tienes permiso para gestionar alertas");
        }
    }
}
