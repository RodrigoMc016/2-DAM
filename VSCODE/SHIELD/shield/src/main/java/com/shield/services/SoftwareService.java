package com.shield.services;

import com.shield.utils.Registro;
import com.shield.model.Rol;
import com.shield.model.Software;
import com.shield.model.Usuario;
import com.shield.repository.AuditoriaRepository;
import com.shield.repository.SoftwareRepository;
import com.shield.security.SesionActual;

import java.sql.SQLException;
import java.util.List;

/** Inventario de software de cada equipo. Solo lo gestionan administradores y técnicos. */
public class SoftwareService {

    private final SoftwareRepository repo = new SoftwareRepository();
    private final AuditoriaRepository auditoria = new AuditoriaRepository();

    public List<Software> listar(int activoId) throws ServiceException {
        exigirGestor();
        try {
            return repo.listar(activoId);
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    public void anadir(int activoId, String nombre, String version) throws ServiceException {
        Usuario actor = exigirGestor();
        String nom = limpiar(nombre);
        String ver = limpiar(version);
        if (nom.isEmpty() || nom.length() > 100) {
            throw new ServiceException("El nombre del programa es obligatorio (máximo 100 caracteres)");
        }
        if (ver.length() > 30) {
            throw new ServiceException("La versión no puede superar los 30 caracteres");
        }
        try {
            if (repo.existe(activoId, nom)) {
                throw new ServiceException("Ese programa ya está en el inventario de este equipo");
            }
            repo.crear(activoId, nom, ver.isEmpty() ? null : ver);
            auditoria.registrar(actor.getId(), actor.getUsername(), "ADD_ASSET_SOFTWARE",
                    "activo=" + activoId + ", " + nom + (ver.isEmpty() ? "" : " " + ver));
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    public void eliminar(int softwareId) throws ServiceException {
        Usuario actor = exigirGestor();
        try {
            Software s = repo.buscar(softwareId)
                    .orElseThrow(() -> new ServiceException("Ese programa ya no está en el inventario"));
            repo.eliminar(softwareId);
            auditoria.registrar(actor.getId(), actor.getUsername(), "REMOVE_ASSET_SOFTWARE",
                    "activo=" + s.activoId() + ", " + s.nombre());
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    private Usuario exigirGestor() throws ServiceException {
        if (!SesionActual.tieneRol(Rol.ADMIN) && !SesionActual.tieneRol(Rol.TECNICO)) {
            throw new ServiceException("No tienes permisos para gestionar el software");
        }
        return SesionActual.getUsuario();
    }

    private String limpiar(String t) {
        return t == null ? "" : t.trim();
    }

    private ServiceException errorBd(SQLException e) {
        Registro.error(e);
        return new ServiceException("Error de base de datos");
    }
}
