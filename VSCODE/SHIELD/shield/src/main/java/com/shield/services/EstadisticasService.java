package com.shield.services;

import com.shield.utils.Registro;
import com.shield.model.Rol;
import com.shield.model.Usuario;
import com.shield.repository.EstadisticasRepository;
import com.shield.repository.EstadisticasRepository.Resumen;
import com.shield.security.SesionActual;

import java.sql.SQLException;
import java.util.Map;

public class EstadisticasService {

    private final EstadisticasRepository repo = new EstadisticasRepository();

    public Resumen resumen() throws ServiceException {
        Usuario u = exigirSesion();
        try {
            // El empleado solo ve sus propias incidencias abiertas.
            return repo.resumen(esEmpleado(u), u.getId());
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    public Map<String, Integer> incidenciasAbiertasPorPrioridad() throws ServiceException {
        Usuario u = exigirSesion();
        try {
            return repo.incidenciasAbiertasPorPrioridad(esEmpleado(u), u.getId());
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    public Map<String, Integer> incidenciasPorEstado() throws ServiceException {
        Usuario u = exigirSesion();
        try {
            return repo.incidenciasPorEstado(esEmpleado(u), u.getId());
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    /** Solo ADMIN y TECNICO pueden ver las alertas. */
    public Map<String, Integer> alertasPendientesPorSeveridad() throws ServiceException {
        Usuario u = exigirSesion();
        if (esEmpleado(u)) {
            throw new ServiceException("No tienes permiso para ver las alertas");
        }
        try {
            return repo.alertasPendientesPorSeveridad();
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    private boolean esEmpleado(Usuario u) {
        return u.getRol() == Rol.EMPLEADO;
    }

    private Usuario exigirSesion() throws ServiceException {
        Usuario u = SesionActual.getUsuario();
        if (u == null) {
            throw new ServiceException("No hay sesión iniciada");
        }
        return u;
    }

    private ServiceException errorBd(SQLException e) {
        Registro.error(e);
        return new ServiceException("No se pudieron cargar las cifras");
    }
}
