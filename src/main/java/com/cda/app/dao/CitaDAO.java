package com.cda.app.dao;

import com.cda.app.model.Cita;
import com.cda.app.util.DBConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CitaDAO {

    private static final String SELECT_BASE = """
        SELECT ci.*, cl.nombre AS cliente_nombre, cl.cedula AS cliente_cedula,
               v.placa AS vehiculo_placa, v.tipo AS vehiculo_tipo
        FROM citas ci
        JOIN clientes cl ON ci.cliente_id = cl.id
        JOIN vehiculos v  ON ci.vehiculo_id = v.id
        """;

    public List<Cita> findAll() throws SQLException {
        List<Cita> list = new ArrayList<>();
        String sql = SELECT_BASE + " ORDER BY ci.fecha DESC";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public List<Cita> findByFecha(LocalDate fecha) throws SQLException {
        List<Cita> list = new ArrayList<>();
        String sql = SELECT_BASE + " WHERE DATE(ci.fecha) = ? ORDER BY ci.fecha";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fecha));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public List<Cita> findByFechaAndEstado(LocalDate fecha, String estado) throws SQLException {
        List<Cita> list = new ArrayList<>();
        boolean filterEstado = estado != null && !estado.equals("todos");
        String sql = SELECT_BASE + " WHERE DATE(ci.fecha) = ?"
            + (filterEstado ? " AND ci.estado = ?" : "")
            + " ORDER BY ci.fecha";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fecha));
            if (filterEstado) ps.setString(2, estado);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public List<Cita> findByEstado(String estado) throws SQLException {
        List<Cita> list = new ArrayList<>();
        boolean filterEstado = estado != null && !estado.equals("todos");
        String sql = SELECT_BASE
            + (filterEstado ? " WHERE ci.estado = ?" : "")
            + " ORDER BY ci.fecha DESC";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (filterEstado) ps.setString(1, estado);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public List<Cita> findByCedula(String cedula, String estado) throws SQLException {
        List<Cita> list = new ArrayList<>();
        boolean filterEstado = estado != null && !estado.equals("todos");
        String sql = SELECT_BASE + " WHERE cl.cedula = ?"
            + (filterEstado ? " AND ci.estado = ?" : "")
            + " ORDER BY ci.fecha DESC";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, cedula.trim());
            if (filterEstado) ps.setString(2, estado);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public void crear(Cita cita) throws SQLException {
        String sql = """
            INSERT INTO citas (cliente_id, vehiculo_id, tarifa_id, fecha, estado, costo, notas)
            VALUES (?,?,?,?,?,?,?)
            """;
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, cita.getClienteId());
            ps.setInt(2, cita.getVehiculoId());
            if (cita.getTarifaId() > 0) ps.setInt(3, cita.getTarifaId());
            else ps.setNull(3, Types.INTEGER);
            ps.setTimestamp(4, Timestamp.valueOf(cita.getFecha()));
            ps.setString(5, cita.getEstado());
            ps.setBigDecimal(6, cita.getCosto());
            ps.setString(7, cita.getNotas());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) cita.setId(keys.getInt(1));
        }
    }

    public void actualizarEstado(int id, String nuevoEstado) throws SQLException {
        String sql = "UPDATE citas SET estado=? WHERE id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nuevoEstado);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public void eliminar(int id) throws SQLException {
        String sql = "DELETE FROM citas WHERE id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    /** Clientes únicos atendidos (estado completada) en una fecha. */
    public int countClientesAtendidosHoy(LocalDate fecha) throws SQLException {
        String sql = "SELECT COUNT(DISTINCT cliente_id) FROM citas WHERE DATE(fecha)=? AND estado='completada'";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fecha));
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /** Citas con estado agendada (pendientes). */
    public int countCitasPendientes() throws SQLException {
        String sql = "SELECT COUNT(*) FROM citas WHERE estado='agendada'";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /** Promedio de costo de citas completadas hoy. */
    public BigDecimal getPromedioIngresoPorVehiculo(LocalDate fecha) throws SQLException {
        String sql = "SELECT COALESCE(AVG(costo),0) FROM citas WHERE DATE(fecha)=? AND estado='completada'";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fecha));
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
        }
    }

    /** Suma costos de citas completadas en una fecha. */
    public BigDecimal getIngresosDelDia(LocalDate fecha) throws SQLException {
        String sql = "SELECT COALESCE(SUM(costo),0) FROM citas WHERE DATE(fecha)=? AND estado='completada'";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fecha));
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
        }
    }

    /** Conteo de citas para una fecha. */
    public int countCitasHoy(LocalDate fecha) throws SQLException {
        String sql = "SELECT COUNT(*) FROM citas WHERE DATE(fecha)=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fecha));
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /** Vehículos por tipo en una fecha. */
    public Map<String, Integer> getVehiculosPorTipo(LocalDate fecha) throws SQLException {
        Map<String, Integer> map = new LinkedHashMap<>();
        String sql = """
            SELECT v.tipo, COUNT(*) AS total
            FROM citas ci JOIN vehiculos v ON ci.vehiculo_id = v.id
            WHERE DATE(ci.fecha) = ?
            GROUP BY v.tipo
            """;
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fecha));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) map.put(rs.getString("tipo"), rs.getInt("total"));
        }
        return map;
    }

    private Cita map(ResultSet rs) throws SQLException {
        Cita cita = new Cita();
        cita.setId(rs.getInt("id"));
        cita.setClienteId(rs.getInt("cliente_id"));
        cita.setVehiculoId(rs.getInt("vehiculo_id"));
        cita.setTarifaId(rs.getInt("tarifa_id"));
        cita.setFecha(rs.getTimestamp("fecha").toLocalDateTime());
        cita.setEstado(rs.getString("estado"));
        cita.setCosto(rs.getBigDecimal("costo"));
        cita.setNotas(rs.getString("notas"));
        cita.setClienteNombre(rs.getString("cliente_nombre"));
        cita.setClienteCedula(rs.getString("cliente_cedula"));
        cita.setVehiculoPlaca(rs.getString("vehiculo_placa"));
        cita.setVehiculoTipo(rs.getString("vehiculo_tipo"));
        return cita;
    }
}
