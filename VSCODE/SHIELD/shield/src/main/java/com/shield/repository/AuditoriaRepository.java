package com.shield.repository;

import com.shield.utils.Registro;
import com.shield.model.RegistroAuditoria;
import com.shield.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class AuditoriaRepository {

    /**
     * Registra un evento en la tabla auditoria.
     * Un fallo al auditar nunca debe romper la operación principal,
     * por eso solo se informa por consola.
     */
    public void registrar(Integer usuarioId, String username, String accion, String detalle) {
        String sql = "INSERT INTO auditoria (usuario_id, username_intento, accion, detalle) VALUES (?, ?, ?, ?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (usuarioId == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, usuarioId);
            }
            ps.setString(2, limitar(username, 50));
            ps.setString(3, limitar(accion, 50));
            ps.setString(4, limitar(detalle, 255));
            ps.executeUpdate();
        } catch (SQLException e) {
            Registro.aviso("No se pudo registrar la auditoría", e);
        }
    }

    /** Últimos registros, del más reciente al más antiguo. accion y texto pueden ser null. */
    public List<RegistroAuditoria> listar(String accion, String texto, int limite) throws SQLException {
        String sql = "SELECT a.id, DATE_FORMAT(a.fecha, '%Y-%m-%d %H:%i:%s'), "
                + "COALESCE(u.username, a.username_intento, '—'), a.accion, COALESCE(a.detalle, '') "
                + "FROM auditoria a LEFT JOIN usuarios u ON u.id = a.usuario_id "
                + "WHERE (? IS NULL OR a.accion = ?) "
                + "AND (? IS NULL OR a.detalle LIKE ? OR a.username_intento LIKE ? OR u.username LIKE ?) "
                + "ORDER BY a.fecha DESC, a.id DESC LIMIT ?";
        String like = texto == null ? null : "%" + texto + "%";
        List<RegistroAuditoria> lista = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, accion);
            ps.setString(2, accion);
            ps.setString(3, like);
            ps.setString(4, like);
            ps.setString(5, like);
            ps.setString(6, like);
            ps.setInt(7, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new RegistroAuditoria(rs.getInt(1), rs.getString(2),
                            rs.getString(3), rs.getString(4), rs.getString(5)));
                }
            }
        }
        return lista;
    }

    /** Acciones distintas que existen en la tabla (para el filtro). */
    public List<String> acciones() throws SQLException {
        List<String> lista = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT DISTINCT accion FROM auditoria ORDER BY accion")) {
            while (rs.next()) {
                lista.add(rs.getString(1));
            }
        }
        return lista;
    }

    private String limitar(String texto, int max) {
        if (texto == null) {
            return null;
        }
        return texto.length() <= max ? texto : texto.substring(0, max);
    }
}
