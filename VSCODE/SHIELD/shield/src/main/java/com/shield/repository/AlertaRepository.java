package com.shield.repository;

import com.shield.model.Alerta;
import com.shield.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class AlertaRepository {

    public record CriticaPendiente(int id, String titulo, Integer activoId) { }

    public record EquipoConflictivo(int activoId, String codigo, int total) { }

    public List<Alerta> listar(boolean soloPendientes) throws SQLException {
        String sql = "SELECT al.id, al.tipo, al.descripcion, al.severidad, al.estado, "
                + "COALESCE(u.username, ''), COALESCE(a.codigo, ''), "
                + "DATE_FORMAT(al.fecha, '%Y-%m-%d %H:%i') "
                + "FROM alertas al "
                + "LEFT JOIN usuarios u ON u.id = al.usuario_id "
                + "LEFT JOIN activos a ON a.id = al.activo_id "
                + "WHERE (? = 0 OR al.estado <> 'CERRADA') "
                + "ORDER BY FIELD(al.severidad, 'CRITICA', 'ALTA', 'MEDIA', 'BAJA'), al.fecha DESC";
        List<Alerta> lista = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, soloPendientes ? 1 : 0);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Alerta(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                            rs.getString(5), rs.getString(6), rs.getString(7), rs.getString(8)));
                }
            }
        }
        return lista;
    }

    public void cambiarEstado(int id, String estado) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE alertas SET estado = ? WHERE id = ?")) {
            ps.setString(1, estado);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    /** Evita duplicar alertas: ¿ya hay una igual (solo pendientes, o de cualquier estado)? */
    public boolean existe(String tipo, String descripcion, boolean soloPendientes) throws SQLException {
        String sql = "SELECT COUNT(*) FROM alertas WHERE tipo = ? AND descripcion = ? "
                + "AND (? = 0 OR estado <> 'CERRADA')";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tipo);
            ps.setString(2, descripcion);
            ps.setInt(3, soloPendientes ? 1 : 0);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public void crear(String tipo, String descripcion, String severidad,
                      Integer usuarioId, Integer activoId) throws SQLException {
        String sql = "INSERT INTO alertas (tipo, descripcion, severidad, usuario_id, activo_id) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tipo);
            ps.setString(2, descripcion.length() <= 255 ? descripcion : descripcion.substring(0, 255));
            ps.setString(3, severidad);
            if (usuarioId == null) {
                ps.setNull(4, Types.INTEGER);
            } else {
                ps.setInt(4, usuarioId);
            }
            if (activoId == null) {
                ps.setNull(5, Types.INTEGER);
            } else {
                ps.setInt(5, activoId);
            }
            ps.executeUpdate();
        }
    }

    // ---------- Consultas que usan las reglas ----------

    /** Logins fallidos de un usuario desde su último login correcto. */
    public int fallidosDesdeUltimoLogin(int usuarioId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM auditoria WHERE usuario_id = ? AND accion = 'LOGIN_FALLIDO' "
                + "AND fecha > COALESCE((SELECT MAX(fecha) FROM auditoria WHERE usuario_id = ? AND accion = 'LOGIN'), "
                + "'2000-01-01 00:00:00')";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, usuarioId);
            ps.setInt(2, usuarioId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** Incidencias CRITICA sin resolver que llevan abiertas más de las horas indicadas. */
    public List<CriticaPendiente> criticasSinResolver(int horas) throws SQLException {
        String sql = "SELECT id, titulo, activo_id FROM incidencias WHERE prioridad = 'CRITICA' "
                + "AND estado NOT IN ('RESUELTA', 'CERRADA') "
                + "AND fecha_creacion < NOW() - INTERVAL ? HOUR";
        List<CriticaPendiente> lista = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, horas);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int activo = rs.getInt(3);
                    lista.add(new CriticaPendiente(rs.getInt(1), rs.getString(2), rs.wasNull() ? null : activo));
                }
            }
        }
        return lista;
    }

    /** Equipos con al menos "minimo" incidencias en los últimos "dias" días. */
    public List<EquipoConflictivo> equiposConflictivos(int minimo, int dias) throws SQLException {
        String sql = "SELECT a.id, a.codigo, COUNT(*) FROM incidencias i JOIN activos a ON a.id = i.activo_id "
                + "WHERE i.fecha_creacion >= NOW() - INTERVAL ? DAY "
                + "GROUP BY a.id, a.codigo HAVING COUNT(*) >= ?";
        List<EquipoConflictivo> lista = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, dias);
            ps.setInt(2, minimo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new EquipoConflictivo(rs.getInt(1), rs.getString(2), rs.getInt(3)));
                }
            }
        }
        return lista;
    }
}
