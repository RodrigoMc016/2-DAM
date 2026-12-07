package com.shield.repository;

import com.shield.model.Software;
import com.shield.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SoftwareRepository {

    public List<Software> listar(int activoId) throws SQLException {
        String sql = "SELECT id, activo_id, nombre, version FROM software WHERE activo_id = ? ORDER BY nombre";
        List<Software> lista = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, activoId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return lista;
    }

    public Optional<Software> buscar(int id) throws SQLException {
        String sql = "SELECT id, activo_id, nombre, version FROM software WHERE id = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapear(rs));
                }
            }
        }
        return Optional.empty();
    }

    public boolean existe(int activoId, String nombre) throws SQLException {
        String sql = "SELECT 1 FROM software WHERE activo_id = ? AND LOWER(nombre) = LOWER(?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, activoId);
            ps.setString(2, nombre);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int crear(int activoId, String nombre, String version) throws SQLException {
        String sql = "INSERT INTO software (activo_id, nombre, version) VALUES (?, ?, ?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, activoId);
            ps.setString(2, nombre);
            ps.setString(3, version);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    public void eliminar(int id) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM software WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private Software mapear(ResultSet rs) throws SQLException {
        return new Software(rs.getInt("id"), rs.getInt("activo_id"), rs.getString("nombre"), rs.getString("version"));
    }
}
