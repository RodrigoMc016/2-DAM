package com.shield.repository;

import com.shield.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class EstadisticasRepository {

    public record Resumen(int activos, int incidenciasAbiertas, int alertasPendientes, int usuariosActivos) { }

    /**
     * Cifras del dashboard. Si soloMias es true, las incidencias abiertas
     * se cuentan solo para el usuario indicado (vista de empleado).
     */
    public Resumen resumen(boolean soloMias, int usuarioId) throws SQLException {
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM activos WHERE estado <> 'BAJA'), "
                + "(SELECT COUNT(*) FROM incidencias WHERE estado NOT IN ('RESUELTA', 'CERRADA') "
                + "   AND (? = 0 OR creador_id = ?)), "
                + "(SELECT COUNT(*) FROM alertas WHERE estado = 'ABIERTA'), "
                + "(SELECT COUNT(*) FROM usuarios WHERE activo = 1)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, soloMias ? 1 : 0);
            ps.setInt(2, usuarioId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new Resumen(rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getInt(4));
            }
        }
    }

    // ---------- Datos para los gráficos ----------

    /** Incidencias abiertas (no resueltas ni cerradas) agrupadas por prioridad. */
    public Map<String, Integer> incidenciasAbiertasPorPrioridad(boolean soloMias, int usuarioId) throws SQLException {
        String sql = "SELECT prioridad, COUNT(*) FROM incidencias "
                + "WHERE estado NOT IN ('RESUELTA', 'CERRADA') AND (? = 0 OR creador_id = ?) "
                + "GROUP BY prioridad";
        return agrupar(sql, List.of("CRITICA", "ALTA", "MEDIA", "BAJA"), soloMias ? 1 : 0, usuarioId);
    }

    /** Todas las incidencias agrupadas por estado (en el orden del flujo). */
    public Map<String, Integer> incidenciasPorEstado(boolean soloMias, int usuarioId) throws SQLException {
        String sql = "SELECT estado, COUNT(*) FROM incidencias "
                + "WHERE (? = 0 OR creador_id = ?) GROUP BY estado";
        return agrupar(sql, List.of("NUEVA", "ASIGNADA", "INVESTIGANDO", "RESUELTA", "CERRADA"),
                soloMias ? 1 : 0, usuarioId);
    }

    /** Alertas no cerradas agrupadas por severidad. */
    public Map<String, Integer> alertasPendientesPorSeveridad() throws SQLException {
        String sql = "SELECT severidad, COUNT(*) FROM alertas WHERE estado <> 'CERRADA' GROUP BY severidad";
        return agrupar(sql, List.of("CRITICA", "ALTA", "MEDIA", "BAJA"));
    }

    /**
     * Ejecuta un "SELECT grupo, COUNT(*) ... GROUP BY grupo" y devuelve un mapa
     * con todos los grupos en el orden indicado (los que no aparecen, con 0).
     */
    private Map<String, Integer> agrupar(String sql, List<String> orden, int... parametros) throws SQLException {
        Map<String, Integer> mapa = new LinkedHashMap<>();
        for (String clave : orden) {
            mapa.put(clave, 0);
        }
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < parametros.length; i++) {
                ps.setInt(i + 1, parametros[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    mapa.put(rs.getString(1), rs.getInt(2));
                }
            }
        }
        return mapa;
    }
}
