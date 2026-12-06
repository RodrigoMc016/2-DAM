package com.shield.repository;

import com.shield.model.MiEquipo;
import com.shield.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class PerfilRepository {

    /** Equipos con asignación vigente (sin fecha de retirada) del usuario. */
    public List<MiEquipo> equiposDe(int usuarioId) throws SQLException {
        String sql = "SELECT a.codigo, a.tipo, a.fabricante, a.modelo, a.numero_serie, s.fecha_asignacion "
                + "FROM asignaciones s JOIN activos a ON a.id = s.activo_id "
                + "WHERE s.usuario_id = ? AND s.fecha_retirada IS NULL ORDER BY s.fecha_asignacion DESC";
        List<MiEquipo> lista = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, usuarioId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("fecha_asignacion");
                    lista.add(new MiEquipo(rs.getString("codigo"), rs.getString("tipo"),
                            rs.getString("fabricante"), rs.getString("modelo"),
                            rs.getString("numero_serie"), ts == null ? null : ts.toLocalDateTime()));
                }
            }
        }
        return lista;
    }
}
