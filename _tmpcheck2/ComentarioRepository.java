package com.shield.repository;

import com.shield.model.Comentario;
import com.shield.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class ComentarioRepository {

    public List<Comentario> listar(int incidenciaId) throws SQLException {
        String sql = "SELECT m.id, m.autor_id, u.nombre, m.contenido, m.fecha "
                + "FROM mensajes m JOIN usuarios u ON u.id = m.autor_id "
                + "WHERE m.incidencia_id = ? ORDER BY m.fecha, m.id";
        List<Comentario> lista = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, incidenciaId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("fecha");
                    lista.add(new Comentario(rs.getInt("id"), rs.getInt("autor_id"), rs.getString("nombre"),
                            rs.getString("contenido"), ts == null ? null : ts.toLocalDateTime()));
                }
            }
        }
        return lista;
    }

    public void crear(int incidenciaId, int autorId, String contenido) throws SQLException {
        String sql = "INSERT INTO mensajes (incidencia_id, autor_id, contenido) VALUES (?, ?, ?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, incidenciaId);
            ps.setInt(2, autorId);
            ps.setString(3, contenido);
            ps.executeUpdate();
        }
    }
}
