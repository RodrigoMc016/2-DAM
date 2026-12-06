package com.shield.repository;

import com.shield.model.Rol;
import com.shield.model.Usuario;
import com.shield.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AsignacionRepository {

    /** Usuarios con la cuenta activa, a los que se puede entregar un equipo. */
    public List<Usuario> listarUsuariosAsignables() throws SQLException {
        List<Usuario> lista = new ArrayList<>();
        String sql = "SELECT id, username, nombre, rol, activo FROM usuarios WHERE activo = TRUE ORDER BY nombre";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        }
        return lista;
    }

    public Optional<Usuario> buscarUsuario(int id) throws SQLException {
        String sql = "SELECT id, username, nombre, rol, activo FROM usuarios WHERE id = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapear(rs));
                }
            }
        }
        return Optional.empty();
    }

    /** Quién tiene ahora el activo (asignación sin fecha de retirada). */
    public Optional<Usuario> usuarioAsignado(int activoId) throws SQLException {
        String sql = "SELECT u.id, u.username, u.nombre, u.rol, u.activo "
                + "FROM asignaciones s JOIN usuarios u ON u.id = s.usuario_id "
                + "WHERE s.activo_id = ? AND s.fecha_retirada IS NULL";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, activoId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapear(rs));
                }
            }
        }
        return Optional.empty();
    }

    // Cada operación cambia la asignación, el estado del activo y el historial
    // en una sola transacción: o se guarda todo o no se guarda nada.

    public void asignar(int activoId, int usuarioId, int actorId, String detalle) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                cambiarEstadoSiEs(c, activoId, "DISPONIBLE", "EN_USO");
                insertarAsignacion(c, activoId, usuarioId, actorId);
                insertarHistorial(c, activoId, actorId, "ASIGNADO", detalle);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public void retirar(int activoId, int actorId, String detalle) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                cerrarAsignacion(c, activoId);
                cambiarEstadoSiEs(c, activoId, "EN_USO", "DISPONIBLE");
                insertarHistorial(c, activoId, actorId, "RETIRADO", detalle);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public void reasignar(int activoId, int nuevoUsuarioId, int actorId, String detalle) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                cerrarAsignacion(c, activoId);
                insertarAsignacion(c, activoId, nuevoUsuarioId, actorId);
                insertarHistorial(c, activoId, actorId, "REASIGNADO", detalle);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    // ---------- Pasos internos (usan la conexión de la transacción) ----------

    private void cambiarEstadoSiEs(Connection c, int activoId, String esperado, String nuevo) throws SQLException {
        String sql = "UPDATE activos SET estado = ? WHERE id = ? AND estado = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nuevo);
            ps.setInt(2, activoId);
            ps.setString(3, esperado);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("El estado del activo cambió mientras se hacía la operación");
            }
        }
    }

    private void cerrarAsignacion(Connection c, int activoId) throws SQLException {
        String sql = "UPDATE asignaciones SET fecha_retirada = CURRENT_TIMESTAMP "
                + "WHERE activo_id = ? AND fecha_retirada IS NULL";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, activoId);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("El activo no tenía una asignación activa");
            }
        }
    }

    private void insertarAsignacion(Connection c, int activoId, int usuarioId, int actorId) throws SQLException {
        String sql = "INSERT INTO asignaciones (activo_id, usuario_id, asignado_por) VALUES (?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, activoId);
            ps.setInt(2, usuarioId);
            ps.setInt(3, actorId);
            ps.executeUpdate();
        }
    }

    private void insertarHistorial(Connection c, int activoId, int usuarioId, String evento, String detalle)
            throws SQLException {
        String sql = "INSERT INTO historial_activos (activo_id, usuario_id, evento, detalle) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, activoId);
            ps.setInt(2, usuarioId);
            ps.setString(3, evento);
            ps.setString(4, detalle);
            ps.executeUpdate();
        }
    }

    private Usuario mapear(ResultSet rs) throws SQLException {
        Usuario u = new Usuario();
        u.setId(rs.getInt("id"));
        u.setUsername(rs.getString("username"));
        u.setNombre(rs.getString("nombre"));
        u.setRol(Rol.valueOf(rs.getString("rol")));
        u.setActivo(rs.getBoolean("activo"));
        return u;
    }
}