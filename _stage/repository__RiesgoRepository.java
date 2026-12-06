package com.shield.repository;

import com.shield.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

public class RiesgoRepository {

    /**
     * Puntos de riesgo por activo: incidencias de los últimos N días ponderadas por prioridad
     * (BAJA 1, MEDIA 2, ALTA 4, CRITICA 8) más 2 si el equipo está en reparación.
     */
    public Map<Integer, Integer> puntosPorActivo(int dias) throws SQLException {
        String sql = "SELECT a.id, "
                + "COALESCE(SUM(CASE i.prioridad WHEN 'BAJA' THEN 1 WHEN 'MEDIA' THEN 2 "
                + "WHEN 'ALTA' THEN 4 WHEN 'CRITICA' THEN 8 ELSE 0 END), 0) "
                + "+ CASE WHEN a.estado = 'REPARACION' THEN 2 ELSE 0 END AS puntos "
                + "FROM activos a LEFT JOIN incidencias i "
                + "ON i.activo_id = a.id AND i.fecha_creacion >= NOW() - INTERVAL ? DAY "
                + "GROUP BY a.id, a.estado";
        Map<Integer, Integer> mapa = new HashMap<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, dias);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    mapa.put(rs.getInt(1), rs.getInt(2));
                }
            }
        }
        return mapa;
    }
}
