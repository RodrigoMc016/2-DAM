package com.shield.repository;

import com.shield.model.Activo;
import com.shield.model.EstadoIncidencia;
import com.shield.model.Incidencia;
import com.shield.model.Prioridad;
import com.shield.model.Rol;
import com.shield.model.TipoActivo;
import com.shield.model.TipoIncidencia;
import com.shield.model.Usuario;
import com.shield.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class IncidenciaRepository {

    private static final String SELECT_BASE = "SELECT i.*, uc.username AS creador, ut.username AS tecnico, a.codigo AS activo_codigo "
            + "FROM incidencias i "
            + "JOIN usuarios uc ON uc.id = i.creador_id "
            + "LEFT JOIN usuarios ut ON ut.id = i.tecnico_id "
            + "LEFT JOIN activos a ON a.id = i.activo_id ";

    public List<Incidencia> listarTodas() throws SQLException {
        return consultarLista(SELECT_BASE + "ORDER BY i.id DESC", null);
    }

    public List<Incidencia> listarPorCreador(int creadorId) throws SQLException {
        return consultarLista(SELECT_BASE + "WHERE i.creador_id = ? ORDER BY i.id DESC", creadorId);
    }

    public Optional<Incidencia> buscarPorId(int id) throws SQLException {
        List<Incidencia> lista = consultarLista(SELECT_BASE + "WHERE i.id = ?", id);
        return lista.isEmpty() ? Optional.empty() : Optional.of(lista.get(0));
    }

    public int crear(Incidencia inc) throws SQLException {
        String sql = "INSERT INTO incidencias (titulo, descripcion, tipo, prioridad, creador_id, activo_id) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = DBConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, inc.getTitulo());
            ps.setString(2, inc.getDescripcion());
            ps.setString(3, inc.getTipo().name());
            ps.setString(4, inc.getPrioridad().name());
            ps.setInt(5, inc.getCreadorId());
            if (inc.getActivoId() == null) {
                ps.setNull(6, Types.INTEGER);
            } else {
                ps.setInt(6, inc.getActivoId());
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        }
    }

    /**
     * Asigna técnico y, si procede, cambia el estado. Falla si otro usuario la
     * cambió antes.
     */
    public void asignarTecnico(int id, int tecnicoId, EstadoIncidencia anterior, EstadoIncidencia nuevo)
            throws SQLException {
        String sql = "UPDATE incidencias SET tecnico_id = ?, estado = ? WHERE id = ? AND estado = ?";
        try (Connection c = DBConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, tecnicoId);
            ps.setString(2, nuevo.name());
            ps.setInt(3, id);
            ps.setString(4, anterior.name());
            if (ps.executeUpdate() == 0) {
                throw new SQLException("La incidencia cambió mientras se hacía la operación");
            }
        }
    }

    public void cambiarEstado(int id, EstadoIncidencia anterior, EstadoIncidencia nuevo) throws SQLException {
        String sql;
        if (nuevo == EstadoIncidencia.RESUELTA) {
            sql = "UPDATE incidencias SET estado = ?, fecha_resolucion = CURRENT_TIMESTAMP "
                    + "WHERE id = ? AND estado = ?";
        } else if (nuevo == EstadoIncidencia.INVESTIGANDO) {
            // Al reabrir, la resolución anterior deja de valer
            sql = "UPDATE incidencias SET estado = ?, fecha_resolucion = NULL WHERE id = ? AND estado = ?";
        } else {
            sql = "UPDATE incidencias SET estado = ? WHERE id = ? AND estado = ?";
        }
        try (Connection c = DBConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nuevo.name());
            ps.setInt(2, id);
            ps.setString(3, anterior.name());
            if (ps.executeUpdate() == 0) {
                throw new SQLException("La incidencia cambió mientras se hacía la operación");
            }
        }
    }

    public void cambiarPrioridad(int id, Prioridad prioridad) throws SQLException {
        String sql = "UPDATE incidencias SET prioridad = ? WHERE id = ?";
        try (Connection c = DBConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, prioridad.name());
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    /**
     * Personal que puede encargarse de una incidencia: técnicos y administradores
     * con la cuenta activa.
     */
    public List<Usuario> listarTecnicos() throws SQLException {
        List<Usuario> lista = new ArrayList<>();
        String sql = "SELECT id, username, nombre, rol, activo FROM usuarios "
                + "WHERE activo = TRUE AND rol IN ('TECNICO', 'ADMIN') ORDER BY nombre";
        try (Connection c = DBConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Usuario u = new Usuario();
                u.setId(rs.getInt("id"));
                u.setUsername(rs.getString("username"));
                u.setNombre(rs.getString("nombre"));
                u.setRol(Rol.valueOf(rs.getString("rol")));
                u.setActivo(rs.getBoolean("activo"));
                lista.add(u);
            }
        }
        return lista;
    }

    /**
     * Equipos que se pueden asociar a una incidencia: todos los que no están de
     * baja
     * (personal técnico) o solo los que el empleado tiene asignados ahora.
     */
    public List<Activo> listarActivosPara(int usuarioId, boolean todos) throws SQLException {
        List<Activo> lista = new ArrayList<>();
        String sql = todos
                ? "SELECT id, codigo, tipo FROM activos WHERE estado <> 'BAJA' ORDER BY codigo"
                : "SELECT a.id, a.codigo, a.tipo FROM activos a "
                        + "JOIN asignaciones s ON s.activo_id = a.id AND s.fecha_retirada IS NULL "
                        + "WHERE s.usuario_id = ? ORDER BY a.codigo";
        try (Connection c = DBConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            if (!todos) {
                ps.setInt(1, usuarioId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Activo a = new Activo();
                    a.setId(rs.getInt("id"));
                    a.setCodigo(rs.getString("codigo"));
                    a.setTipo(TipoActivo.valueOf(rs.getString("tipo")));
                    lista.add(a);
                }
            }
        }
        return lista;
    }

    // ---------- Internos ----------

    private List<Incidencia> consultarLista(String sql, Integer parametro) throws SQLException {
        List<Incidencia> lista = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            if (parametro != null) {
                ps.setInt(1, parametro);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return lista;
    }

    private Incidencia mapear(ResultSet rs) throws SQLException {
        Incidencia i = new Incidencia();
        i.setId(rs.getInt("id"));
        i.setTitulo(rs.getString("titulo"));
        i.setDescripcion(rs.getString("descripcion"));
        i.setTipo(TipoIncidencia.valueOf(rs.getString("tipo")));
        i.setPrioridad(Prioridad.valueOf(rs.getString("prioridad")));
        i.setEstado(EstadoIncidencia.valueOf(rs.getString("estado")));
        i.setCreadorId(rs.getInt("creador_id"));
        i.setCreador(rs.getString("creador"));

        int tecnicoId = rs.getInt("tecnico_id");
        i.setTecnicoId(rs.wasNull() ? null : tecnicoId);
        i.setTecnico(rs.getString("tecnico"));

        int activoId = rs.getInt("activo_id");
        i.setActivoId(rs.wasNull() ? null : activoId);
        i.setActivoCodigo(rs.getString("activo_codigo"));

        Timestamp creada = rs.getTimestamp("fecha_creacion");
        i.setFechaCreacion(creada == null ? null : creada.toLocalDateTime());
        Timestamp resuelta = rs.getTimestamp("fecha_resolucion");
        i.setFechaResolucion(resuelta == null ? null : resuelta.toLocalDateTime());
        return i;
    }
}