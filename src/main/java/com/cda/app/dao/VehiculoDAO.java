package com.cda.app.dao;

import com.cda.app.model.Vehiculo;
import com.cda.app.util.DBConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class VehiculoDAO {

    private static final String SELECT_BASE = """
        SELECT v.*, cl.nombre AS cliente_nombre, cl.cedula AS cliente_cedula
        FROM vehiculos v
        JOIN clientes cl ON v.cliente_id = cl.id
        """;

    public Optional<Vehiculo> findByPlaca(String placa) throws SQLException {
        String sql = "SELECT * FROM vehiculos WHERE placa = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, placa.toUpperCase());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return Optional.of(mapSimple(rs));
        }
        return Optional.empty();
    }

    public List<Vehiculo> findAll() throws SQLException {
        List<Vehiculo> list = new ArrayList<>();
        String sql = SELECT_BASE + " ORDER BY v.placa";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapFull(rs));
        }
        return list;
    }

    public List<Vehiculo> findByClienteId(int clienteId) throws SQLException {
        List<Vehiculo> list = new ArrayList<>();
        String sql = "SELECT * FROM vehiculos WHERE cliente_id = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, clienteId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapSimple(rs));
        }
        return list;
    }

    public List<Vehiculo> searchByPlaca(String placa) throws SQLException {
        List<Vehiculo> list = new ArrayList<>();
        String sql = SELECT_BASE + " WHERE v.placa LIKE ? ORDER BY v.placa";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, "%" + placa.toUpperCase() + "%");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapFull(rs));
        }
        return list;
    }

    public List<Vehiculo> searchByCedula(String cedula) throws SQLException {
        List<Vehiculo> list = new ArrayList<>();
        String sql = SELECT_BASE + " WHERE cl.cedula LIKE ? ORDER BY v.placa";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, "%" + cedula + "%");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapFull(rs));
        }
        return list;
    }

    public void crear(Vehiculo v) throws SQLException {
        String sql = "INSERT INTO vehiculos (cliente_id, placa, tipo, modelo) VALUES (?,?,?,?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, v.getClienteId());
            ps.setString(2, v.getPlaca().toUpperCase());
            ps.setString(3, v.getTipo());
            ps.setInt(4, v.getModelo());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) v.setId(keys.getInt(1));
        }
    }

    public void actualizar(Vehiculo v) throws SQLException {
        String sql = "UPDATE vehiculos SET placa=?, tipo=?, modelo=? WHERE id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, v.getPlaca().toUpperCase());
            ps.setString(2, v.getTipo());
            ps.setInt(3, v.getModelo());
            ps.setInt(4, v.getId());
            ps.executeUpdate();
        }
    }

    public List<Vehiculo> findByEstadoTecno(String estado) throws SQLException {
        String where = switch (estado) {
            case "vencida"    -> "WHERE v.fecha_vencimiento IS NOT NULL AND v.fecha_vencimiento < CURDATE()";
            case "por_vencer" -> "WHERE v.fecha_vencimiento IS NOT NULL AND v.fecha_vencimiento >= CURDATE() AND v.fecha_vencimiento < DATE_ADD(CURDATE(), INTERVAL 30 DAY)";
            case "vigente"    -> "WHERE v.fecha_vencimiento IS NOT NULL AND v.fecha_vencimiento >= DATE_ADD(CURDATE(), INTERVAL 30 DAY)";
            default           -> "WHERE v.fecha_inicio_tecno IS NULL";
        };
        List<Vehiculo> list = new ArrayList<>();
        String sql = SELECT_BASE + " " + where + " ORDER BY v.placa";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapFull(rs));
        }
        return list;
    }

    public int countByEstadoTecno(String estado) throws SQLException {
        String sql = switch (estado) {
            case "vencida"    -> "SELECT COUNT(*) FROM vehiculos WHERE fecha_vencimiento IS NOT NULL AND fecha_vencimiento < CURDATE()";
            case "por_vencer" -> "SELECT COUNT(*) FROM vehiculos WHERE fecha_vencimiento IS NOT NULL AND fecha_vencimiento >= CURDATE() AND fecha_vencimiento < DATE_ADD(CURDATE(), INTERVAL 30 DAY)";
            case "vigente"    -> "SELECT COUNT(*) FROM vehiculos WHERE fecha_vencimiento IS NOT NULL AND fecha_vencimiento >= DATE_ADD(CURDATE(), INTERVAL 30 DAY)";
            default           -> "SELECT COUNT(*) FROM vehiculos WHERE fecha_inicio_tecno IS NULL";
        };
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public void actualizarPropietario(int vehiculoId, int nuevoClienteId) throws SQLException {
        String sql = "UPDATE vehiculos SET cliente_id=? WHERE id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, nuevoClienteId);
            ps.setInt(2, vehiculoId);
            ps.executeUpdate();
        }
    }

    public void actualizarFechasTecno(int id, LocalDate inicio) throws SQLException {
        LocalDate vencimiento = inicio.plusDays(365);
        String sql = "UPDATE vehiculos SET fecha_inicio_tecno=?, fecha_vencimiento=? WHERE id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(inicio));
            ps.setDate(2, Date.valueOf(vencimiento));
            ps.setInt(3, id);
            ps.executeUpdate();
        }
    }

    public void eliminar(int id) throws SQLException {
        String sql = "DELETE FROM vehiculos WHERE id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private Vehiculo mapSimple(ResultSet rs) throws SQLException {
        return new Vehiculo(
            rs.getInt("id"), rs.getInt("cliente_id"),
            rs.getString("placa"), rs.getString("tipo"), rs.getInt("modelo"));
    }

    private Vehiculo mapFull(ResultSet rs) throws SQLException {
        Vehiculo v = mapSimple(rs);
        Date di = rs.getDate("fecha_inicio_tecno");
        Date dv = rs.getDate("fecha_vencimiento");
        if (di != null) v.setFechaInicioTecno(di.toLocalDate());
        if (dv != null) v.setFechaVencimiento(dv.toLocalDate());
        v.setClienteNombre(rs.getString("cliente_nombre"));
        v.setClienteCedula(rs.getString("cliente_cedula"));
        return v;
    }
}
