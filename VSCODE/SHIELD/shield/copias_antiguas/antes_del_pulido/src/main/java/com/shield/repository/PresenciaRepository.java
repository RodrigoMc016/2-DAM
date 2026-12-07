package com.shield.repository;

import com.shield.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/** Guarda si cada usuario tiene la aplicación abierta ahora mismo. */
public class PresenciaRepository {

    /** "Sigo aquí": se llama cada pocos segundos mientras la sesión está abierta. */
    public void latido(int usuarioId) throws SQLException {
        actualizar("UPDATE usuarios SET conectado = 1, ultima_conexion = NOW() WHERE id = ?", usuarioId);
    }

    /** Al cerrar sesión o la ventana. ultima_conexion se conserva para mostrar "última vez". */
    public void desconectar(int usuarioId) throws SQLException {
        actualizar("UPDATE usuarios SET conectado = 0 WHERE id = ?", usuarioId);
    }

    private void actualizar(String sql, int usuarioId) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, usuarioId);
            ps.executeUpdate();
        }
    }
}
