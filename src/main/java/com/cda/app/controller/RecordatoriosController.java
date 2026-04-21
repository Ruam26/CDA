package com.cda.app.controller;

import com.cda.app.dao.RecordatorioLogDAO;
import com.cda.app.dao.VehiculoDAO;
import com.cda.app.model.RecordatorioLog;
import com.cda.app.model.RecordatorioLog.Tipo;
import com.cda.app.service.EmailService;
import com.cda.app.service.RecordatorioService;
import com.cda.app.service.WhatsAppService;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.prefs.Preferences;

public class RecordatoriosController {

    private static final String PREF_ACTIVO = "recordatorios.activo";
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML private ToggleButton toggleActivo;
    @FXML private Label        lblEstadoServicio;

    @FXML private Label lblContPorVencer;
    @FXML private Label lblContVencidas;
    @FXML private Label lblContCitas;
    @FXML private Label lblUltimoTecnoVencer;
    @FXML private Label lblUltimoTecnoVencida;
    @FXML private Label lblUltimoCita;

    @FXML private Label lblCanalEmail;
    @FXML private Label lblCanalWhatsApp;

    @FXML private TableView<RecordatorioLog>   tableHistorial;
    @FXML private TableColumn<RecordatorioLog, String> colFechaEnvio;
    @FXML private TableColumn<RecordatorioLog, String> colTipoRec;
    @FXML private TableColumn<RecordatorioLog, String> colClienteRec;
    @FXML private TableColumn<RecordatorioLog, String> colDetalle;
    @FXML private TableColumn<RecordatorioLog, String> colEmailOk;
    @FXML private TableColumn<RecordatorioLog, String> colWaOk;

    private final RecordatorioService service    = new RecordatorioService();
    private final RecordatorioLogDAO  logDAO     = new RecordatorioLogDAO();
    private final VehiculoDAO         vehiculoDAO = new VehiculoDAO();
    private final Preferences         prefs      = Preferences.userNodeForPackage(RecordatoriosController.class);

    @FXML
    public void initialize() {
        configurarColumnas();
        boolean activo = prefs.getBoolean(PREF_ACTIVO, false);
        toggleActivo.setSelected(activo);
        actualizarEstadoUI(activo);
        cargarCanales();
        cargarContadores();
        cargarHistorial();
    }

    @FXML
    void onToggleActivo() {
        boolean activo = toggleActivo.isSelected();
        prefs.putBoolean(PREF_ACTIVO, activo);
        actualizarEstadoUI(activo);
    }

    @FXML
    void onProcesarAhora() {
        Button btn = (Button) tableHistorial.getScene().lookup(".btn-primary");
        if (btn != null) btn.setDisable(true);

        new Thread(() -> {
            try {
                RecordatorioService.Resultado r = service.procesarTodos();
                Platform.runLater(() -> {
                    if (btn != null) btn.setDisable(false);
                    cargarContadores();
                    cargarHistorial();
                    Alert alert = new Alert(Alert.AlertType.INFORMATION);
                    alert.setTitle("Recordatorios procesados");
                    alert.setHeaderText(null);
                    alert.setContentText(
                        "Enviados: " + r.enviados() +
                        "\nOmitidos (ya enviados este mes): " + r.omitidos() +
                        "\nErrores: " + r.errores());
                    alert.showAndWait();
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    if (btn != null) btn.setDisable(false);
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Error al procesar");
                    alert.setContentText(e.getMessage());
                    alert.showAndWait();
                });
            }
        }, "recordatorios-thread").start();
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private void actualizarEstadoUI(boolean activo) {
        if (activo) {
            toggleActivo.setText("ACTIVO");
            lblEstadoServicio.setText("El servicio esta activado");
            lblEstadoServicio.setStyle("-fx-text-fill:#66bb6a;-fx-font-size:12px;");
        } else {
            toggleActivo.setText("INACTIVO");
            lblEstadoServicio.setText("El servicio esta desactivado");
            lblEstadoServicio.setStyle("-fx-text-fill:#ef5350;-fx-font-size:12px;");
        }
    }

    private void cargarCanales() {
        EmailService    emailSvc = new EmailService();
        WhatsAppService waSvc    = new WhatsAppService();

        lblCanalEmail.setText("Email: " + (emailSvc.isHabilitado() ? "Activo" : "Inactivo"));
        lblCanalEmail.setStyle(emailSvc.isHabilitado()
            ? "-fx-font-size:12px;-fx-text-fill:#66bb6a;"
            : "-fx-font-size:12px;-fx-text-fill:#ef5350;");

        lblCanalWhatsApp.setText("WhatsApp: " + (waSvc.isHabilitado() ? "Activo" : "Inactivo"));
        lblCanalWhatsApp.setStyle(waSvc.isHabilitado()
            ? "-fx-font-size:12px;-fx-text-fill:#66bb6a;"
            : "-fx-font-size:12px;-fx-text-fill:#ef5350;");
    }

    private void cargarContadores() {
        try {
            int porVencer = vehiculoDAO.countByEstadoTecno("por_vencer");
            int vencidas  = vehiculoDAO.countByEstadoTecno("vencida");

            lblContPorVencer.setText(String.valueOf(porVencer));
            lblContVencidas.setText(String.valueOf(vencidas));

            // citas de manana
            java.time.LocalDate manana = java.time.LocalDate.now().plusDays(1);
            com.cda.app.dao.CitaDAO citaDAO = new com.cda.app.dao.CitaDAO();
            int citas = citaDAO.findByFechaAndEstado(manana, "agendada").size();
            lblContCitas.setText(String.valueOf(citas));

            // ultimo envio por tipo
            List<RecordatorioLog> logs = logDAO.findRecientes(100);
            logs.stream().filter(l -> l.getTipo() == Tipo.tecno_por_vencer).findFirst()
                .ifPresent(l -> lblUltimoTecnoVencer.setText(
                    "Ultimo: " + (l.getEnviadoEn() != null ? l.getEnviadoEn().format(FMT) : "-")));
            logs.stream().filter(l -> l.getTipo() == Tipo.tecno_vencida).findFirst()
                .ifPresent(l -> lblUltimoTecnoVencida.setText(
                    "Ultimo: " + (l.getEnviadoEn() != null ? l.getEnviadoEn().format(FMT) : "-")));
            logs.stream().filter(l -> l.getTipo() == Tipo.cita).findFirst()
                .ifPresent(l -> lblUltimoCita.setText(
                    "Ultimo: " + (l.getEnviadoEn() != null ? l.getEnviadoEn().format(FMT) : "-")));

        } catch (SQLException e) {
            System.err.println("[RecordatoriosController] Error cargando contadores: " + e.getMessage());
        }
    }

    private void cargarHistorial() {
        try {
            List<RecordatorioLog> logs = logDAO.findRecientes(50);
            tableHistorial.getItems().setAll(logs);
        } catch (SQLException e) {
            System.err.println("[RecordatoriosController] Error cargando historial: " + e.getMessage());
        }
    }

    private void configurarColumnas() {
        colFechaEnvio.setCellValueFactory(c -> {
            RecordatorioLog r = c.getValue();
            String val = r.getEnviadoEn() != null ? r.getEnviadoEn().format(FMT) : "-";
            return new SimpleStringProperty(val);
        });
        colTipoRec.setCellValueFactory(c -> {
            switch (c.getValue().getTipo()) {
                case tecno_por_vencer: return new SimpleStringProperty("Tecno por vencer");
                case tecno_vencida:    return new SimpleStringProperty("Tecno vencida");
                case cita:             return new SimpleStringProperty("Recordatorio cita");
                default:               return new SimpleStringProperty("-");
            }
        });
        colClienteRec.setCellValueFactory(c ->
            new SimpleStringProperty(c.getValue().getClienteNombre() != null
                ? c.getValue().getClienteNombre() : "-"));
        colDetalle.setCellValueFactory(c ->
            new SimpleStringProperty(c.getValue().getDetalle() != null
                ? c.getValue().getDetalle() : "-"));
        colEmailOk.setCellValueFactory(c ->
            new SimpleStringProperty(c.getValue().isEmailEnviado() ? "OK" : "-"));
        colWaOk.setCellValueFactory(c ->
            new SimpleStringProperty(c.getValue().isWhatsappEnviado() ? "OK" : "-"));

        colEmailOk.setStyle("-fx-alignment:CENTER;");
        colWaOk.setStyle("-fx-alignment:CENTER;");
    }
}
