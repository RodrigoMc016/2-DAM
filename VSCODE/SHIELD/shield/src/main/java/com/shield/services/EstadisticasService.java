package com.shield.services;

import com.shield.model.Rol;
import com.shield.model.Usuario;
import com.shield.repository.EstadisticasRepository;
import com.shield.repository.EstadisticasRepository.Resumen;
import com.shield.security.SesionActual;

import java.sql.SQLException;

public class EstadisticasService {

    private final EstadisticasRepository repo = new EstadisticasRepository();

    public Resumen resumen() throws ServiceException {
        Usuario u = SesionActual.getUsuario();
        if (u == null) {
            throw new ServiceException("No hay sesión iniciada");
        }
        try {
            // El empleado solo ve sus propias incidencias abiertas.
            return repo.resumen(u.getRol() == Rol.EMPLEADO, u.getId());
        } catch (SQLException e) {
            e.printStackTrace();
            throw new ServiceException("No se pudieron cargar las cifras");
        }
    }
}
