package com.cda.app.service;

// Patron de diseno: Facade
// Esta clase actua como fachada que simplifica la interaccion con los subsistemas
// de base de datos (DAOs), envio de email y WhatsApp (Strategy), y logica de negocio.
// El controlador solo necesita llamar a procesarTodos() sin conocer los detalles internos.

import com.cda.app.dao.CitaDAO;
import com.cda.app.dao.RecordatorioLogDAO;
import com.cda.app.dao.VehiculoDAO;
import com.cda.app.model.Cita;
import com.cda.app.model.RecordatorioLog;
import com.cda.app.model.RecordatorioLog.Tipo;
import com.cda.app.model.Vehiculo;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class RecordatorioService {

    private final VehiculoDAO        vehiculoDAO = new VehiculoDAO();
    private final CitaDAO            citaDAO     = new CitaDAO();
    private final RecordatorioLogDAO logDAO      = new RecordatorioLogDAO();

    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FMT_HORA  = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public record Resultado(int enviados, int omitidos, int errores) {}

    public Resultado procesarTodos() throws SQLException {
        int enviados = 0, omitidos = 0, errores = 0;
        String mesAnio = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));

        // ── 1. Tecnomecanica por vencer (30 dias) ───────────────────────────
        List<Vehiculo> porVencer = vehiculoDAO.findByEstadoTecno("por_vencer");
        for (Vehiculo v : porVencer) {
            if (logDAO.yaEnviadoEsteMes(Tipo.tecno_por_vencer, v.getId(), null, mesAnio)) {
                omitidos++; continue;
            }
            String asunto   = "Su tecnomecanica vence pronto - " + v.getPlaca();
            String msgHtml  = mensajeTecnoPorVencer(v);
            String msgPlano = msgPlano(v, "por_vencer");
            String correo   = obtenerCorreo(v.getId());
            String tel      = obtenerTelefono(v.getId());

            // Patron Strategy: se inyectan las estrategias de notificacion en tiempo de ejecucion
            boolean email = new EmailNotificacionStrategy(asunto).enviar(correo, msgHtml);
            boolean wa    = new WhatsAppNotificacionStrategy().enviar(tel, msgPlano);

            if (email || wa) {
                guardarLog(Tipo.tecno_por_vencer, v.getId(), null, v.getClienteId(), mesAnio, email, wa);
                enviados++;
            } else errores++;
        }

        // ── 2. Tecnomecanica vencida ─────────────────────────────────────────
        List<Vehiculo> vencidas = vehiculoDAO.findByEstadoTecno("vencida");
        for (Vehiculo v : vencidas) {
            if (logDAO.yaEnviadoEsteMes(Tipo.tecno_vencida, v.getId(), null, mesAnio)) {
                omitidos++; continue;
            }
            String asunto   = "Tecnomecanica VENCIDA - " + v.getPlaca();
            String msgHtml  = mensajeTecnoVencida(v);
            String msgPlano = msgPlano(v, "vencida");
            String correo   = obtenerCorreo(v.getId());
            String tel      = obtenerTelefono(v.getId());

            // Patron Strategy
            boolean email = new EmailNotificacionStrategy(asunto).enviar(correo, msgHtml);
            boolean wa    = new WhatsAppNotificacionStrategy().enviar(tel, msgPlano);

            if (email || wa) {
                guardarLog(Tipo.tecno_vencida, v.getId(), null, v.getClienteId(), mesAnio, email, wa);
                enviados++;
            } else errores++;
        }

        // ── 3. Citas proximas (manana) ───────────────────────────────────────
        LocalDate manana = LocalDate.now().plusDays(1);
        List<Cita> citas = citaDAO.findByFechaAndEstado(manana, "agendada");
        for (Cita cita : citas) {
            if (logDAO.yaEnviadoEsteMes(Tipo.cita, null, cita.getId(), mesAnio)) {
                omitidos++; continue;
            }
            String asunto   = "Recordatorio de cita - " + cita.getVehiculoPlaca();
            String msgHtml  = mensajeCita(cita);
            String msgPlano = msgPlanoCita(cita);
            String correo   = obtenerCorreoPorClienteId(cita.getClienteId());
            String tel      = obtenerTelefonoPorClienteId(cita.getClienteId());

            // Patron Strategy
            boolean email = new EmailNotificacionStrategy(asunto).enviar(correo, msgHtml);
            boolean wa    = new WhatsAppNotificacionStrategy().enviar(tel, msgPlano);

            if (email || wa) {
                guardarLog(Tipo.cita, null, cita.getId(), cita.getClienteId(), mesAnio, email, wa);
                enviados++;
            } else errores++;
        }

        return new Resultado(enviados, omitidos, errores);
    }

    // ── Mensajes HTML para email ─────────────────────────────────────────────

    private String mensajeTecnoPorVencer(Vehiculo v) {
        return "<h2 style='color:#F3A800'>CDA Scooters</h2>"
            + "<p>Estimado cliente,</p>"
            + "<p>La tecnomecanica del vehiculo <b>" + v.getPlaca() + "</b> "
            + "(" + v.getTipo() + " " + v.getModelo() + ") "
            + "vence el <b>" + v.getFechaVencimiento().format(FMT_FECHA) + "</b>.</p>"
            + "<p>Agenda tu cita a tiempo para evitar sanciones.</p>"
            + "<p><b>CDA Scooters - Revision Tecnico Mecanica</b></p>";
    }

    private String mensajeTecnoVencida(Vehiculo v) {
        return "<h2 style='color:#ef5350'>CDA Scooters</h2>"
            + "<p>Estimado cliente,</p>"
            + "<p>La tecnomecanica del vehiculo <b>" + v.getPlaca() + "</b> "
            + "vencio el <b>" + v.getFechaVencimiento().format(FMT_FECHA) + "</b>.</p>"
            + "<p><b>Circular con tecnomecanica vencida genera multa.</b> Agenda tu revision cuanto antes.</p>"
            + "<p><b>CDA Scooters - Revision Tecnico Mecanica</b></p>";
    }

    private String mensajeCita(Cita cita) {
        return "<h2 style='color:#F3A800'>CDA Scooters</h2>"
            + "<p>Estimado cliente,</p>"
            + "<p>Le recordamos que tiene una cita agendada para el vehiculo "
            + "<b>" + cita.getVehiculoPlaca() + "</b> "
            + "el dia <b>" + cita.getFecha().format(FMT_HORA) + "</b>.</p>"
            + "<p>Por favor llegue 10 minutos antes.</p>"
            + "<p><b>CDA Scooters - Revision Tecnico Mecanica</b></p>";
    }

    // ── Mensajes de texto plano para WhatsApp ────────────────────────────────

    private String msgPlano(Vehiculo v, String tipo) {
        if ("por_vencer".equals(tipo))
            return "CDA Scooters: La tecnomecanica de su vehiculo " + v.getPlaca()
                + " vence el " + v.getFechaVencimiento().format(FMT_FECHA)
                + ". Agende su cita a tiempo.";
        return "CDA Scooters: La tecnomecanica de su vehiculo " + v.getPlaca()
            + " VENCIO el " + v.getFechaVencimiento().format(FMT_FECHA)
            + ". Circular con tecno vencida genera multa. Agenda ya.";
    }

    private String msgPlanoCita(Cita cita) {
        return "CDA Scooters: Recordatorio - tiene cita para "
            + cita.getVehiculoPlaca() + " el "
            + cita.getFecha().format(FMT_HORA) + ". Por favor llegue 10 min antes.";
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private void guardarLog(Tipo tipo, Integer vidId, Integer citaId, int clienteId,
                            String mes, boolean email, boolean wa) {
        try {
            // Patron Builder: construye RecordatorioLog paso a paso con valores explicitos
            RecordatorioLog log = new RecordatorioLog.Builder()
                .tipo(tipo)
                .vehiculoId(vidId)
                .citaId(citaId)
                .clienteId(clienteId)
                .mesAnio(mes)
                .emailEnviado(email)
                .whatsappEnviado(wa)
                .enviadoEn(LocalDateTime.now())
                .build();
            logDAO.guardar(log);
        } catch (SQLException e) {
            System.err.println("[RecordatorioService] Error guardando log: " + e.getMessage());
        }
    }

    private String obtenerCorreo(int vehiculoId) {
        try {
            List<Vehiculo> all = vehiculoDAO.findAll();
            return all.stream().filter(v -> v.getId() == vehiculoId)
                .findFirst().map(v -> obtenerCorreoPorClienteId(v.getClienteId())).orElse("");
        } catch (Exception e) { return ""; }
    }

    private String obtenerTelefono(int vehiculoId) {
        try {
            List<Vehiculo> all = vehiculoDAO.findAll();
            return all.stream().filter(v -> v.getId() == vehiculoId)
                .findFirst().map(v -> obtenerTelefonoPorClienteId(v.getClienteId())).orElse("");
        } catch (Exception e) { return ""; }
    }

    private String obtenerCorreoPorClienteId(int clienteId) {
        try (var c = com.cda.app.util.DBConnection.getConnection();
             var ps = c.prepareStatement("SELECT correo FROM clientes WHERE id=?")) {
            ps.setInt(1, clienteId);
            var rs = ps.executeQuery();
            return rs.next() ? rs.getString(1) : "";
        } catch (Exception e) { return ""; }
    }

    private String obtenerTelefonoPorClienteId(int clienteId) {
        try (var c = com.cda.app.util.DBConnection.getConnection();
             var ps = c.prepareStatement("SELECT telefono FROM clientes WHERE id=?")) {
            ps.setInt(1, clienteId);
            var rs = ps.executeQuery();
            return rs.next() ? rs.getString(1) : "";
        } catch (Exception e) { return ""; }
    }
}
