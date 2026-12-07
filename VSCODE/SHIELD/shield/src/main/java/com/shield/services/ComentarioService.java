package com.shield.services;

import com.shield.utils.Registro;
import com.shield.model.Comentario;
import com.shield.model.EstadoIncidencia;
import com.shield.model.Incidencia;
import com.shield.model.Rol;
import com.shield.model.Usuario;
import com.shield.repository.AuditoriaRepository;
import com.shield.repository.ComentarioRepository;
import com.shield.repository.IncidenciaRepository;
import com.shield.security.SesionActual;

import java.sql.SQLException;
import java.util.List;

/** Conversación dentro de cada incidencia. */
public class ComentarioService {

    public static final int MAX_LONGITUD = 1000;

    private final ComentarioRepository repo = new ComentarioRepository();
    private final IncidenciaRepository incidencias = new IncidenciaRepository();
    private final AuditoriaRepository auditoria = new AuditoriaRepository();

    public List<Comentario> listar(int incidenciaId) throws ServiceException {
        try {
            comprobarAcceso(incidenciaId);
            return repo.listar(incidenciaId);
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    public void comentar(int incidenciaId, String texto) throws ServiceException {
        String t = texto == null ? "" : texto.trim();
        if (t.isEmpty()) {
            throw new ServiceException("Escribe un mensaje");
        }
        if (t.length() > MAX_LONGITUD) {
            throw new ServiceException("El mensaje no puede superar los " + MAX_LONGITUD + " caracteres");
        }
        try {
            Incidencia inc = comprobarAcceso(incidenciaId);
            if (inc.getEstado() == EstadoIncidencia.CERRADA) {
                throw new ServiceException("La incidencia está cerrada y ya no admite mensajes");
            }
            Usuario yo = SesionActual.getUsuario();
            repo.crear(incidenciaId, yo.getId(), t);
            auditoria.registrar(yo.getId(), yo.getUsername(), "COMMENT_INCIDENT", "id=" + incidenciaId);
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    /** Un empleado solo entra en sus propias incidencias; el personal técnico, en todas. */
    private Incidencia comprobarAcceso(int incidenciaId) throws ServiceException, SQLException {
        if (!SesionActual.haySesion()) {
            throw new ServiceException("Debes iniciar sesión");
        }
        Usuario yo = SesionActual.getUsuario();
        Incidencia inc = incidencias.buscarPorId(incidenciaId)
                .orElseThrow(() -> new ServiceException("La incidencia ya no existe"));
        if (yo.getRol() == Rol.EMPLEADO && inc.getCreadorId() != yo.getId()) {
            throw new ServiceException("No tienes acceso a esta incidencia");
        }
        return inc;
    }

    private ServiceException errorBd(SQLException e) {
        Registro.error(e);
        return new ServiceException("Error de base de datos");
    }
}
