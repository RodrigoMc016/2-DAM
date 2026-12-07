package com.shield.services;

import com.shield.utils.Registro;
import com.shield.model.RegistroAuditoria;
import com.shield.model.Rol;
import com.shield.repository.AuditoriaRepository;
import com.shield.security.SesionActual;

import java.sql.SQLException;
import java.util.List;

public class AuditoriaService {

    private static final int LIMITE = 500;

    private final AuditoriaRepository repo = new AuditoriaRepository();

    public List<RegistroAuditoria> listar(String accion, String texto) throws ServiceException {
        exigirAdmin();
        String a = (accion == null || accion.isBlank()) ? null : accion;
        String t = (texto == null || texto.isBlank()) ? null : texto.trim();
        try {
            return repo.listar(a, t, LIMITE);
        } catch (SQLException e) {
            Registro.error(e);
            throw new ServiceException("No se pudo leer la auditoría");
        }
    }

    public List<String> acciones() throws ServiceException {
        exigirAdmin();
        try {
            return repo.acciones();
        } catch (SQLException e) {
            Registro.error(e);
            throw new ServiceException("No se pudo leer la auditoría");
        }
    }

    public int limite() {
        return LIMITE;
    }

    private void exigirAdmin() throws ServiceException {
        if (!SesionActual.tieneRol(Rol.ADMIN)) {
            throw new ServiceException("Solo el administrador puede consultar la auditoría");
        }
    }
}
