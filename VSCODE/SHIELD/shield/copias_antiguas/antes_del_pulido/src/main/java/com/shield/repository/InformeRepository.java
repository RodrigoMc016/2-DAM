package com.shield.repository;

import com.shield.model.InformeMensual;
import com.shield.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class InformeRepository {

    public InformeMensual cargar(int anio, int mes) throws SQLException {
        LocalDateTime desde = LocalDateTime.of(anio, mes, 1, 0, 0);
        LocalDateTime hasta = desde.plusMonths(1);
        Timestamp d = Timestamp.valueOf(desde);
        Timestamp h = Timestamp.valueOf(hasta);

        try (Connection c = DBConnection.getConnection()) {
            int nuevas = contar(c, "SELECT COUNT(*) FROM incidencias WHERE fecha_creacion >= ? AND fecha_creacion < ?", d, h);
            int resueltas = contar(c, "SELECT COUNT(*) FROM incidencias WHERE fecha_resolucion >= ? AND fecha_resolucion < ?", d, h);
            Map<String, Integer> prioridad = agrupar(c, "prioridad", new String[]{"CRITICA", "ALTA", "MEDIA", "BAJA"}, d, h);
            Map<String, Integer> tipo = agrupar(c, "tipo", new String[]{"SEGURIDAD", "TECNICA"}, d, h);
            int alertas = contar(c, "SELECT COUNT(*) FROM alertas WHERE fecha >= ? AND fecha < ?", d, h);
            int ok = contar(c, "SELECT COUNT(*) FROM auditoria WHERE accion = 'LOGIN' AND fecha >= ? AND fecha < ?", d, h);
            int mal = contar(c, "SELECT COUNT(*) FROM auditoria WHERE accion = 'LOGIN_FALLIDO' AND fecha >= ? AND fecha < ?", d, h);
            int equipos = contar(c, "SELECT COUNT(*) FROM activos WHERE estado <> 'BAJA' AND ? IS NOT NULL AND ? IS NOT NULL", d, h);
            int reparacion = contar(c, "SELECT COUNT(*) FROM activos WHERE estado = 'REPARACION' AND ? IS NOT NULL AND ? IS NOT NULL", d, h);

            List<String[]> top = new ArrayList<>();
            String sql = "SELECT a.codigo, COUNT(*) n FROM incidencias i JOIN activos a ON a.id = i.activo_id "
                    + "WHERE i.fecha_creacion >= ? AND i.fecha_creacion < ? GROUP BY a.id, a.codigo "
                    + "ORDER BY n DESC, a.codigo LIMIT 5";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setTimestamp(1, d);
                ps.setTimestamp(2, h);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        top.add(new String[]{rs.getString(1), String.valueOf(rs.getInt(2))});
                    }
                }
            }
            return new InformeMensual(anio, mes, nuevas, resueltas, prioridad, tipo, alertas, ok, mal,
                    equipos, reparacion, top);
        }
    }

    private int contar(Connection c, String sql, Timestamp d, Timestamp h) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, d);
            ps.setTimestamp(2, h);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** Cuenta incidencias del mes por una columna ENUM; el nombre de columna sale de código, nunca del usuario. */
    private Map<String, Integer> agrupar(Connection c, String columna, String[] orden, Timestamp d, Timestamp h) throws SQLException {
        Map<String, Integer> mapa = new LinkedHashMap<>();
        for (String o : orden) {
            mapa.put(o, 0);
        }
        String sql = "SELECT " + columna + ", COUNT(*) FROM incidencias WHERE fecha_creacion >= ? AND fecha_creacion < ? GROUP BY " + columna;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, d);
            ps.setTimestamp(2, h);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    mapa.put(rs.getString(1), rs.getInt(2));
                }
            }
        }
        return mapa;
    }
}
