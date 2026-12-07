package com.shield.services;

import com.shield.model.Usuario;
import com.shield.repository.PresenciaRepository;
import com.shield.security.SesionActual;

import java.sql.SQLException;

/**
 * Estado "En línea".
 *
 * Cómo funciona:
 *  - Mientras la app está abierta, el panel manda un "latido" cada 5 segundos
 *    (conectado = 1, ultima_conexion = ahora).
 *  - Al cerrar sesión o cerrar la ventana se pone conectado = 0 al momento.
 *  - Si la app se cierra de golpe (se cuelga, se apaga el PC...) no llega el aviso,
 *    pero los latidos dejan de llegar: pasados SEGUNDOS_EN_LINEA segundos sin latido
 *    el usuario se considera desconectado igualmente.
 */
public class PresenciaService {

    public static final int SEGUNDOS_EN_LINEA = 15;

    private final PresenciaRepository repo = new PresenciaRepository();

    public void latido() throws ServiceException {
        Usuario u = SesionActual.getUsuario();
        if (u == null) {
            return;
        }
        try {
            repo.latido(u.getId());
        } catch (SQLException e) {
            System.err.println("Presencia - error de base de datos: " + e.getMessage());
            throw new ServiceException("No se pudo actualizar el estado en línea. ¿Has ejecutado database/presencia.sql?");
        }
    }

    /** Nunca lanza excepción: se usa al salir y no debe impedir cerrar la sesión. */
    public void desconectar() {
        Usuario u = SesionActual.getUsuario();
        if (u == null) {
            return;
        }
        try {
            repo.desconectar(u.getId());
        } catch (SQLException e) {
            System.err.println("Presencia - no se pudo marcar la desconexión: " + e.getMessage());
        }
    }
}
