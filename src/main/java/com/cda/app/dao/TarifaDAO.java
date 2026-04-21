package com.cda.app.dao;

import com.cda.app.model.Tarifa;
import com.cda.app.util.DBConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TarifaDAO {

    public List<Tarifa> findAll() throws SQLException {
        List<Tarifa> list = new ArrayList<>();
        String sql = "SELECT * FROM tarifas ORDER BY tipo, modelo_desde";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public List<Tarifa> findActivas() throws SQLException {
        List<Tarifa> list = new ArrayList<>();
        String sql = "SELECT * FROM tarifas WHERE activa = 1 ORDER BY tipo, modelo_desde";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public Optional<Tarifa> findByTipoAndModelo(String tipo, int modelo) throws SQLException {
        String sql = """
            SELECT * FROM tarifas
            WHERE tipo = ? AND modelo_desde <= ? AND modelo_hasta >= ? AND activa = 1
            ORDER BY vigente_desde DESC LIMIT 1
            """;
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tipo);
            ps.setInt(2, modelo);
            ps.setInt(3, modelo);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return Optional.of(map(rs));
        }
        return Optional.empty();
    }

    public void crear(Tarifa t) throws SQLException {
        String sql = """
            INSERT INTO tarifas (tipo, modelo_desde, modelo_hasta, costo, vigente_desde, vigente_hasta, activa)
            VALUES (?,?,?,?,?,?,?)
            """;
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, t.getTipo());
            ps.setInt(2, t.getModeloDesde());
            ps.setInt(3, t.getModeloHasta());
            ps.setBigDecimal(4, t.getCosto());
            ps.setDate(5, Date.valueOf(t.getVigenteDesde()));
            ps.setDate(6, t.getVigenteHasta() != null ? Date.valueOf(t.getVigenteHasta()) : null);
            ps.setBoolean(7, t.isActiva());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) t.setId(keys.getInt(1));
        }
    }

    public void actualizar(Tarifa t) throws SQLException {
        String sql = """
            UPDATE tarifas SET tipo=?, modelo_desde=?, modelo_hasta=?,
            costo=?, vigente_desde=?, vigente_hasta=?, activa=? WHERE id=?
            """;
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, t.getTipo());
            ps.setInt(2, t.getModeloDesde());
            ps.setInt(3, t.getModeloHasta());
            ps.setBigDecimal(4, t.getCosto());
            ps.setDate(5, Date.valueOf(t.getVigenteDesde()));
            ps.setDate(6, t.getVigenteHasta() != null ? Date.valueOf(t.getVigenteHasta()) : null);
            ps.setBoolean(7, t.isActiva());
            ps.setInt(8, t.getId());
            ps.executeUpdate();
        }
    }

    public void eliminar(int id) throws SQLException {
        String sql = "UPDATE tarifas SET activa=0 WHERE id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private Tarifa map(ResultSet rs) throws SQLException {
        Date hasta = rs.getDate("vigente_hasta");
        return new Tarifa(
            rs.getInt("id"),
            rs.getString("tipo"),
            rs.getInt("modelo_desde"),
            rs.getInt("modelo_hasta"),
            rs.getBigDecimal("costo"),
            rs.getDate("vigente_desde").toLocalDate(),
            hasta != null ? hasta.toLocalDate() : null,
            rs.getBoolean("activa")
        );
    }
}
