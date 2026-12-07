package com.shield.services;

import com.shield.utils.Registro;
import com.shield.model.Activo;
import com.shield.model.EstadoActivo;
import com.shield.model.Rol;
import com.shield.model.Usuario;
import com.shield.repository.ActivoRepository;
import com.shield.repository.AsignacionRepository;
import com.shield.repository.AuditoriaRepository;
import com.shield.security.SesionActual;

import java.sql.SQLException;
import java.util.List;

public class AsignacionService {

    private final AsignacionRepository repo = new AsignacionRepository();
    private final ActivoRepository activoRepo = new ActivoRepository();
    private final AuditoriaRepository auditoria = new AuditoriaRepository();

    public List<Usuario> usuariosAsignables() throws ServiceException {
        exigirGestor();
        try {
            return repo.listarUsuariosAsignables();
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    public void asignar(int activoId, int usuarioId) throws ServiceException {
        Usuario actor = exigirGestor();

        try {
            Activo activo = obtenerActivo(activoId);

            if (activo.getEstado() == EstadoActivo.BAJA) {
                throw new ServiceException("El activo está dado de baja y no se puede asignar");
            }
            if (activo.getEstado() == EstadoActivo.REPARACION) {
                throw new ServiceException("El activo está en reparación y no se puede asignar");
            }
            if (activo.getEstado() == EstadoActivo.EN_USO) {
                throw new ServiceException("El activo ya está asignado. Usa Reasignar");
            }

            Usuario destino = obtenerDestino(usuarioId);

            repo.asignar(activoId, usuarioId, actor.getId(), "Asignado a " + destino.getUsername());
            auditoria.registrar(actor.getId(), actor.getUsername(), "ASSIGN_ASSET",
                    "activo=" + activo.getCodigo() + ", usuario=" + destino.getUsername());
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    public void retirar(int activoId) throws ServiceException {
        Usuario actor = exigirGestor();

        try {
            Activo activo = obtenerActivo(activoId);
            Usuario actual = obtenerAsignado(activo);

            repo.retirar(activoId, actor.getId(), "Retirado a " + actual.getUsername());
            auditoria.registrar(actor.getId(), actor.getUsername(), "UNASSIGN_ASSET",
                    "activo=" + activo.getCodigo() + ", usuario=" + actual.getUsername());
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    public void reasignar(int activoId, int nuevoUsuarioId) throws ServiceException {
        Usuario actor = exigirGestor();

        try {
            Activo activo = obtenerActivo(activoId);
            Usuario actual = obtenerAsignado(activo);
            Usuario destino = obtenerDestino(nuevoUsuarioId);

            if (destino.getId() == actual.getId()) {
                throw new ServiceException("El activo ya está asignado a ese usuario");
            }

            repo.reasignar(activoId, nuevoUsuarioId, actor.getId(),
                    "De " + actual.getUsername() + " a " + destino.getUsername());
            auditoria.registrar(actor.getId(), actor.getUsername(), "REASSIGN_ASSET",
                    "activo=" + activo.getCodigo() + ", de=" + actual.getUsername()
                            + ", a=" + destino.getUsername());
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    // ---------- Comprobaciones comunes ----------

    private Activo obtenerActivo(int activoId) throws ServiceException, SQLException {
        return activoRepo.buscarPorId(activoId)
                .orElseThrow(() -> new ServiceException("El activo ya no existe"));
    }

    private Usuario obtenerDestino(int usuarioId) throws ServiceException, SQLException {
        Usuario destino = repo.buscarUsuario(usuarioId)
                .orElseThrow(() -> new ServiceException("El usuario ya no existe"));
        if (!destino.isActivo()) {
            throw new ServiceException("La cuenta de ese usuario está desactivada");
        }
        return destino;
    }

    private Usuario obtenerAsignado(Activo activo) throws ServiceException, SQLException {
        if (activo.getEstado() != EstadoActivo.EN_USO) {
            throw new ServiceException("El activo no está asignado a nadie");
        }
        return repo.usuarioAsignado(activo.getId())
                .orElseThrow(() -> new ServiceException("El activo no tiene una asignación activa"));
    }

    private Usuario exigirGestor() throws ServiceException {
        if (!SesionActual.tieneRol(Rol.ADMIN) && !SesionActual.tieneRol(Rol.TECNICO)) {
            throw new ServiceException("No tienes permisos para gestionar asignaciones");
        }
        return SesionActual.getUsuario();
    }

    private ServiceException errorBd(SQLException e) {
        Registro.error(e);
        return new ServiceException("Error de base de datos");
    }
}