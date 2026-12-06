package com.shield.repository;

import com.shield.model.Conversacion;
import com.shield.model.MensajeChat;
import com.shield.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ChatRepository {

    private static final String SELECT_MENSAJE =
            "SELECT m.id, m.emisor_id, u.nombre, m.contenido, m.fecha "
            + "FROM chat_mensajes m JOIN usuarios u ON u.id = m.emisor_id ";

    /** Mensajes del canal General con id mayor que desdeId (los más recientes, en orden). */
    public List<MensajeChat> mensajesGeneral(int desdeId, int limite) throws SQLException {
        String sql = SELECT_MENSAJE
                + "WHERE m.receptor_id IS NULL AND m.id > ? ORDER BY m.id DESC LIMIT ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, desdeId);
            ps.setInt(2, limite);
            return leerMensajes(ps);
        }
    }

    /** Mensajes privados entre dos usuarios con id mayor que desdeId. */
    public List<MensajeChat> mensajesPrivados(int yo, int otro, int desdeId, int limite) throws SQLException {
        String sql = SELECT_MENSAJE
                + "WHERE ((m.emisor_id = ? AND m.receptor_id = ?) OR (m.emisor_id = ? AND m.receptor_id = ?)) "
                + "AND m.id > ? ORDER BY m.id DESC LIMIT ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, yo);
            ps.setInt(2, otro);
            ps.setInt(3, otro);
            ps.setInt(4, yo);
            ps.setInt(5, desdeId);
            ps.setInt(6, limite);
            return leerMensajes(ps);
        }
    }

    private List<MensajeChat> leerMensajes(PreparedStatement ps) throws SQLException {
        List<MensajeChat> lista = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new MensajeChat(rs.getInt(1), rs.getInt(2), rs.getString(3),
                        rs.getString(4), rs.getTimestamp(5).toLocalDateTime()));
            }
        }
        // Se pidieron del más nuevo al más viejo para aplicar el LIMIT; se muestran al revés.
        Collections.reverse(lista);
        return lista;
    }

    public void enviar(int emisorId, Integer receptorId, String contenido) throws SQLException {
        String sql = "INSERT INTO chat_mensajes (emisor_id, receptor_id, contenido) VALUES (?, ?, ?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, emisorId);
            if (receptorId == null) {
                ps.setNull(2, Types.INTEGER);
            } else {
                ps.setInt(2, receptorId);
            }
            ps.setString(3, contenido);
            ps.executeUpdate();
        }
    }

    /**
     * Usuarios activos con los que se puede hablar, con sus mensajes sin leer.
     * Primero los que tienen conversación más reciente.
     */
    public List<Conversacion> contactos(int yo, int segundosEnLinea) throws SQLException {
        String sql = "SELECT * FROM ("
                + " SELECT u.id, u.nombre, u.rol, u.ultima_conexion,"
                + "  (u.conectado = 1 AND u.ultima_conexion > NOW() - INTERVAL ? SECOND) AS en_linea,"
                + "  (SELECT COUNT(*) FROM chat_mensajes m WHERE m.emisor_id = u.id AND m.receptor_id = ? AND m.leido = 0) AS no_leidos,"
                + "  (SELECT MAX(m.id) FROM chat_mensajes m WHERE (m.emisor_id = u.id AND m.receptor_id = ?)"
                + "     OR (m.emisor_id = ? AND m.receptor_id = u.id)) AS ultimo"
                + " FROM usuarios u WHERE u.activo = 1 AND u.id <> ?"
                + ") t ORDER BY COALESCE(t.ultimo, 0) DESC, t.nombre";
        List<Conversacion> lista = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, segundosEnLinea);
            ps.setInt(2, yo);
            ps.setInt(3, yo);
            ps.setInt(4, yo);
            ps.setInt(5, yo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    boolean enLinea = rs.getBoolean("en_linea");
                    Timestamp ultima = rs.getTimestamp("ultima_conexion");
                    // Si está en línea no hace falta la hora (y así la lista no cambia en cada latido)
                    LocalDateTime ultimaConexion = (enLinea || ultima == null) ? null : ultima.toLocalDateTime();
                    lista.add(new Conversacion(rs.getInt("id"), rs.getString("nombre"),
                            rs.getString("rol"), rs.getInt("no_leidos"), enLinea, ultimaConexion));
                }
            }
        }
        return lista;
    }

    public int noLeidosPrivados(int yo) throws SQLException {
        String sql = "SELECT COUNT(*) FROM chat_mensajes WHERE receptor_id = ? AND leido = 0";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, yo);
            return contar(ps);
        }
    }

    public int noLeidosGeneral(int yo) throws SQLException {
        String sql = "SELECT COUNT(*) FROM chat_mensajes WHERE receptor_id IS NULL AND emisor_id <> ? "
                + "AND id > COALESCE((SELECT ultimo_id FROM chat_lectura_general WHERE usuario_id = ?), 0)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, yo);
            ps.setInt(2, yo);
            return contar(ps);
        }
    }

    public void marcarLeidos(int yo, int otro) throws SQLException {
        String sql = "UPDATE chat_mensajes SET leido = 1 WHERE emisor_id = ? AND receptor_id = ? AND leido = 0";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, otro);
            ps.setInt(2, yo);
            ps.executeUpdate();
        }
    }

    public void marcarGeneralLeido(int yo, int ultimoId) throws SQLException {
        String sql = "INSERT INTO chat_lectura_general (usuario_id, ultimo_id) VALUES (?, ?) "
                + "ON DUPLICATE KEY UPDATE ultimo_id = GREATEST(ultimo_id, ?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, yo);
            ps.setInt(2, ultimoId);
            ps.setInt(3, ultimoId);
            ps.executeUpdate();
        }
    }

    public boolean usuarioActivo(int id) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM usuarios WHERE id = ? AND activo = 1")) {
            ps.setInt(1, id);
            return contar(ps) > 0;
        }
    }

    private int contar(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
