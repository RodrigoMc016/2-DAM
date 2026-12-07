package com.shield.services;

import com.shield.utils.Registro;
import com.shield.model.Rol;
import com.shield.repository.RiesgoRepository;
import com.shield.security.SesionActual;

import java.sql.SQLException;
import java.util.Map;

/** Puntuación de riesgo de cada equipo según sus incidencias recientes. */
public class RiesgoService {

    public static final int DIAS = 90;

    private final RiesgoRepository repo = new RiesgoRepository();

    public Map<Integer, Integer> puntos() throws ServiceException {
        if (!SesionActual.tieneRol(Rol.ADMIN) && !SesionActual.tieneRol(Rol.TECNICO)) {
            throw new ServiceException("No tienes permisos para esta operación");
        }
        try {
            return repo.puntosPorActivo(DIAS);
        } catch (SQLException e) {
            Registro.error(e);
            throw new ServiceException("Error de base de datos");
        }
    }

    /** 0-3 puntos: BAJA, 4-9: MEDIA, 10 o más: ALTA (se reutilizan los colores de las prioridades). */
    public static String nivel(int puntos) {
        if (puntos >= 10) {
            return "ALTA";
        }
        return puntos >= 4 ? "MEDIA" : "BAJA";
    }
}
