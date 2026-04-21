package com.cda.app.dao;

import com.cda.app.model.RecordatorioLog;
import com.cda.app.model.RecordatorioLog.Tipo;
import com.cda.app.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class RecordatorioLogDAO {

    public boolean yaEnviadoEsteMes(Tipo tipo, Integer vehiculoId, Integer citaId, String mesAnio)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM recordatorios_log WHERE tipo=? AND mes_anio=?"
            + (vehiculoId != null ? " AND vehiculo_id=?" : " AND vehiculo_id IS NULL")
            + (citaId    != null ? " AND cita_id=?"     : " AND cita_id IS NULL");
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tipo.name());
            ps.setString(2, mesAnio);
            int idx = 3;
            if (vehiculoId != null) ps.setInt(idx++, vehiculoId);
            if (citaId     != null) ps.setInt(idx,   citaId);
            ResultSet rs = ps.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        }
    }

    public void guardar(RecordatorioLog log) throws SQLException {
        String sql = """
            INSERT INTO recordatorios_log
              (tipo, vehiculo_id, cita_id, cliente_id, mes_anio, email_enviado, whatsapp_enviado)
            VALUES (?,?,?,?,?,?,?)
            """;
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, log.getTipo().name());
            if (log.getVehiculoId() != null) ps.setInt(2, log.getVehiculoId());
            else ps.setNull(2, Types.INTEGER);
            if (log.getCitaId() != null) ps.setInt(3, log.getCitaId());
            else ps.setNull(3, Types.INTEGER);
            ps.setInt(4, log.getClienteId());
            ps.setString(5, log.getMesAnio());
            ps.setBoolean(6, log.isEmailEnviado());
            ps.setBoolean(7, log.isWhatsappEnviado());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) log.setId(keys.getInt(1));
        }
    }

    public List<RecordatorioLog> findRecientes(int limite) throws SQLException {
        String sql = """
            SELECT rl.*, cl.nombre AS cliente_nombre,
                   COALESCE(v.placa, CONCAT('Cita #', rl.cita_id)) AS detalle
            FROM recordatorios_log rl
            JOIN clientes cl ON rl.cliente_id = cl.id
            LEFT JOIN vehiculos v ON rl.vehiculo_id = v.id
            ORDER BY rl.enviado_en DESC
            LIMIT ?
            """;
        List<RecordatorioLog> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limite);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                RecordatorioLog r = new RecordatorioLog();
                r.setId(rs.getInt("id"));
                r.setTipo(Tipo.valueOf(rs.getString("tipo")));
                r.setClienteId(rs.getInt("cliente_id"));
                r.setMesAnio(rs.getString("mes_anio"));
                r.setEmailEnviado(rs.getBoolean("email_enviado"));
                r.setWhatsappEnviado(rs.getBoolean("whatsapp_enviado"));
                Timestamp ts = rs.getTimestamp("enviado_en");
                if (ts != null) r.setEnviadoEn(ts.toLocalDateTime());
                r.setClienteNombre(rs.getString("cliente_nombre"));
                r.setDetalle(rs.getString("detalle"));
                list.add(r);
            }
        }
        return list;
    }
}
