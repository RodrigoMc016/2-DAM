package com.shield.repository;

import com.shield.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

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
}
