package com.cda.app.controller;

import com.cda.app.dao.CitaDAO;
import com.cda.app.dao.ClienteDAO;
import com.cda.app.dao.VehiculoDAO;
import com.cda.app.model.*;
import com.cda.app.service.TarifaService;
import com.cda.app.util.Validators;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Locale;
import java.util.Optional;

public class IngresoController {

    // ── Pasos ──
    @FXML private VBox stepCliente;
    @FXML private VBox stepVehiculo;
    @FXML private VBox stepCita;
    @FXML private Label lblStep;

    // ── Indicadores ──
    @FXML private Label indStep1, indStep2, indStep3;

    // ── Paso 1: Cliente ──
    @FXML private TextField txtCedula;
    @FXML private TextField txtNombreCliente;
    @FXML private TextField txtTelefono;
    @FXML private TextField txtCorreoCliente;
    @FXML private TextField txtDireccion;

    // ── Paso 2: Vehículo ──
    @FXML private TextField    txtPlaca;
    @FXML private ComboBox<String> cmbTipo;
    @FXML private TextField    txtModelo;
    @FXML private Label        lblVehiculoEstado;

    // ── Paso 3: Cita ──
    @FXML private DatePicker   dpFecha;
    @FXML private ComboBox<String> cmbHora;
    @FXML private Label        lblTarifa;
    @FXML private TextArea     txtNotas;

    // ── Botones nav ──
    @FXML private Button btnAnterior;
    @FXML private Button btnSiguiente;
    @FXML private Button btnGuardar;

    private int currentStep = 1;
    private Cliente  clienteActual;
    private Vehiculo vehiculoActual;
    private Tarifa   tarifaActual;
    private boolean  transferirPropietario = false;

    private final ClienteDAO  clienteDAO  = new ClienteDAO();
    private final VehiculoDAO vehiculoDAO = new VehiculoDAO();
    private final CitaDAO     citaDAO     = new CitaDAO();
    private final TarifaService tarifaService = new TarifaService();
    private final NumberFormat moneda = NumberFormat.getNumberInstance(new Locale("es","CO"));

    @FXML
    public void initialize() {
        cmbTipo.getItems().addAll("moto", "particular", "publico", "carga_ligera");
        // Horas disponibles cada 30 min de 6:00 a 17:30
        for (int h = 6; h < 18; h++) {
            cmbHora.getItems().add(String.format("%02d:00", h));
            cmbHora.getItems().add(String.format("%02d:30", h));
        }
        dpFecha.setValue(LocalDate.now());
        cmbHora.setValue("08:00");

        // Auto-calcular tarifa cuando cambia tipo o modelo
        cmbTipo.setOnAction(e -> recalcularTarifa());
        txtModelo.textProperty().addListener((obs, old, nv) -> recalcularTarifa());

        mostrarPaso(1);
    }

    // ──────────────── BUSCAR CLIENTE ────────────────

    @FXML
    void onBuscarCliente() {
        String cedula = txtCedula.getText().trim();
        if (cedula.isEmpty()) return;
        try {
            Optional<Cliente> opt = clienteDAO.findByCedula(cedula);
            opt.ifPresentOrElse(c -> {
                clienteActual = c;
                txtNombreCliente.setText(c.getNombre());
                txtTelefono.setText(c.getTelefono());
                txtCorreoCliente.setText(c.getCorreo());
                txtDireccion.setText(c.getDireccion());
                mostrarInfo("Cliente encontrado: " + c.getNombre());
            }, () -> {
                clienteActual = null;
                limpiarFormCliente(false);
                mostrarInfo("Cliente no encontrado. Complete los datos.");
            });
        } catch (SQLException e) {
            mostrarError("Error buscando cliente: " + e.getMessage());
        }
    }

    // ──────────────── BUSCAR VEHÍCULO ────────────────

    @FXML
    void onBuscarVehiculo() {
        String placa = txtPlaca.getText().trim().toUpperCase();
        if (placa.isEmpty()) return;
        txtPlaca.setText(placa);
        transferirPropietario = false;
        try {
            Optional<Vehiculo> opt = vehiculoDAO.findByPlaca(placa);
            if (opt.isPresent()) {
                Vehiculo v = opt.get();
                // Verificar si el vehiculo pertenece a otro cliente
                if (clienteActual != null && v.getClienteId() != clienteActual.getId()) {
                    Optional<Cliente> propietarioActual = clienteDAO.findById(v.getClienteId());
                    String nombreProp = propietarioActual.map(Cliente::getNombre).orElse("propietario desconocido");
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.setTitle("Cambio de propietario");
                    confirm.setHeaderText("Este vehiculo ya esta registrado");
                    confirm.setContentText(
                        "La placa " + placa + " esta a nombre de: " + nombreProp +
                        ".\n\n¿Desea transferirla a " + clienteActual.getNombre() + "?");
                    confirm.getButtonTypes().setAll(ButtonType.YES, ButtonType.NO);
                    Optional<ButtonType> res = confirm.showAndWait();
                    transferirPropietario = res.isPresent() && res.get() == ButtonType.YES;
                }
                vehiculoActual = v;
                cmbTipo.setValue(v.getTipo());
                txtModelo.setText(String.valueOf(v.getModelo()));
                cmbTipo.setDisable(true);
                txtModelo.setEditable(false);
                String estado = transferirPropietario
                    ? "Propietario sera actualizado al guardar."
                    : "Vehiculo ya registrado – datos cargados.";
                String color = transferirPropietario ? "#F3A800" : "#66bb6a";
                lblVehiculoEstado.setText(estado);
                lblVehiculoEstado.setStyle("-fx-text-fill:" + color + ";-fx-font-size:12px;");
                recalcularTarifa();
            } else {
                vehiculoActual = null;
                cmbTipo.setValue(null);
                txtModelo.clear();
                cmbTipo.setDisable(false);
                txtModelo.setEditable(true);
                lblVehiculoEstado.setText("Vehiculo nuevo – complete tipo y año.");
                lblVehiculoEstado.setStyle("-fx-text-fill:#aaaaaa;-fx-font-size:12px;");
            }
        } catch (SQLException e) {
            mostrarError("Error buscando vehiculo: " + e.getMessage());
        }
    }

    // ──────────────── NAVEGACIÓN ────────────────

    @FXML
    void onSiguiente() {
        if (currentStep == 1 && validarPaso1()) {
            if (guardarOActualizarCliente()) mostrarPaso(2);
        } else if (currentStep == 2 && validarPaso2()) {
            if (guardarOActualizarVehiculo()) { recalcularTarifa(); mostrarPaso(3); }
        }
    }

    @FXML
    void onAnterior() {
        if (currentStep > 1) mostrarPaso(currentStep - 1);
    }

    @FXML
    void onGuardar() {
        if (!validarPaso3()) return;
        try {
            LocalDate fecha = dpFecha.getValue();
            String[] partes = cmbHora.getValue().split(":");
            LocalDateTime fechaHora = LocalDateTime.of(fecha,
                LocalTime.of(Integer.parseInt(partes[0]), Integer.parseInt(partes[1])));

            Cita cita = new Cita();
            cita.setClienteId(clienteActual.getId());
            cita.setVehiculoId(vehiculoActual.getId());
            cita.setFecha(fechaHora);
            cita.setEstado("agendada");
            cita.setNotas(txtNotas.getText().trim());
            if (tarifaActual != null) {
                cita.setTarifaId(tarifaActual.getId());
                cita.setCosto(tarifaActual.getCosto());
            } else {
                cita.setCosto(BigDecimal.ZERO);
            }

            citaDAO.crear(cita);
            mostrarInfo("¡Cita agendada correctamente! ID: " + cita.getId());
            resetWizard();
        } catch (SQLException e) {
            mostrarError("Error guardando la cita: " + e.getMessage());
        }
    }

    // ──────────────── VALIDACIONES ────────────────

    private boolean validarPaso1() {
        if (!Validators.notEmpty(txtCedula.getText())) { mostrarError("La cédula es requerida."); return false; }
        if (!Validators.isValidCedula(txtCedula.getText())) { mostrarError("Cédula inválida."); return false; }
        if (!Validators.notEmpty(txtNombreCliente.getText())) { mostrarError("El nombre es requerido."); return false; }
        return true;
    }

    private boolean validarPaso2() {
        if (!Validators.isValidPlaca(txtPlaca.getText())) { mostrarError("Placa inválida (ej: ABC123)."); return false; }
        if (cmbTipo.getValue() == null) { mostrarError("Seleccione el tipo de vehículo."); return false; }
        try {
            int modelo = Integer.parseInt(txtModelo.getText().trim());
            if (!Validators.isValidModelo(modelo)) { mostrarError("Año de modelo inválido."); return false; }
        } catch (NumberFormatException e) { mostrarError("El año debe ser numérico."); return false; }
        return true;
    }

    private boolean validarPaso3() {
        if (dpFecha.getValue() == null) { mostrarError("Seleccione una fecha."); return false; }
        if (cmbHora.getValue() == null) { mostrarError("Seleccione una hora."); return false; }
        return true;
    }

    // ──────────────── GUARDAR EN BD ────────────────

    private boolean guardarOActualizarCliente() {
        try {
            String cedula = txtCedula.getText().trim();
            if (clienteActual == null) {
                Optional<Cliente> existente = clienteDAO.findByCedula(cedula);
                if (existente.isPresent()) {
                    clienteActual = existente.get();
                } else {
                    clienteActual = new Cliente();
                    clienteActual.setCedula(cedula);
                    clienteActual.setNombre(txtNombreCliente.getText().trim());
                    clienteActual.setTelefono(txtTelefono.getText().trim());
                    clienteActual.setCorreo(txtCorreoCliente.getText().trim());
                    clienteActual.setDireccion(txtDireccion.getText().trim());
                    clienteDAO.crear(clienteActual);
                }
            } else {
                clienteActual.setNombre(txtNombreCliente.getText().trim());
                clienteActual.setTelefono(txtTelefono.getText().trim());
                clienteActual.setCorreo(txtCorreoCliente.getText().trim());
                clienteActual.setDireccion(txtDireccion.getText().trim());
                clienteDAO.actualizar(clienteActual);
            }
            return true;
        } catch (SQLException e) {
            mostrarError("Error guardando cliente: " + e.getMessage());
            return false;
        }
    }

    private boolean guardarOActualizarVehiculo() {
        try {
            String placa = txtPlaca.getText().trim().toUpperCase();
            Optional<Vehiculo> opt = vehiculoDAO.findByPlaca(placa);
            if (opt.isPresent()) {
                vehiculoActual = opt.get();
                if (transferirPropietario) {
                    vehiculoDAO.actualizarPropietario(vehiculoActual.getId(), clienteActual.getId());
                    vehiculoActual.setClienteId(clienteActual.getId());
                    transferirPropietario = false;
                }
            } else {
                vehiculoActual = new Vehiculo();
                vehiculoActual.setClienteId(clienteActual.getId());
                vehiculoActual.setPlaca(placa);
                vehiculoActual.setTipo(cmbTipo.getValue());
                vehiculoActual.setModelo(Integer.parseInt(txtModelo.getText().trim()));
                vehiculoDAO.crear(vehiculoActual);
            }
            return true;
        } catch (SQLException e) {
            mostrarError("Error guardando vehiculo: " + e.getMessage());
            return false;
        }
    }

    private void recalcularTarifa() {
        String tipo = cmbTipo.getValue();
        String modeloStr = txtModelo.getText().trim();
        if (tipo == null || modeloStr.isEmpty()) {
            lblTarifa.setText("Seleccione tipo y año del vehículo");
            return;
        }
        try {
            int modelo = Integer.parseInt(modeloStr);
            Optional<Tarifa> opt = tarifaService.getTarifa(tipo, modelo);
            if (opt.isPresent()) {
                tarifaActual = opt.get();
                lblTarifa.setText("$ " + moneda.format(tarifaActual.getCosto()));
            } else {
                tarifaActual = null;
                lblTarifa.setText("Sin tarifa configurada para este vehículo");
            }
        } catch (NumberFormatException ignored) {
            lblTarifa.setText("Año inválido");
        }
    }

    // ──────────────── UI HELPERS ────────────────

    private void mostrarPaso(int paso) {
        currentStep = paso;
        stepCliente.setVisible(paso == 1); stepCliente.setManaged(paso == 1);
        stepVehiculo.setVisible(paso == 2); stepVehiculo.setManaged(paso == 2);
        stepCita.setVisible(paso == 3);    stepCita.setManaged(paso == 3);

        lblStep.setText("Paso " + paso + " de 3");
        btnAnterior.setVisible(paso > 1);
        btnSiguiente.setVisible(paso < 3);
        btnGuardar.setVisible(paso == 3);
        btnGuardar.setManaged(paso == 3);

        actualizarIndicadores(paso);
    }

    private void actualizarIndicadores(int paso) {
        indStep1.getStyleClass().removeAll("step-active", "step-done");
        indStep2.getStyleClass().removeAll("step-active", "step-done");
        indStep3.getStyleClass().removeAll("step-active", "step-done");

        if (paso == 1) indStep1.getStyleClass().add("step-active");
        if (paso == 2) { indStep1.getStyleClass().add("step-done"); indStep2.getStyleClass().add("step-active"); }
        if (paso == 3) { indStep1.getStyleClass().add("step-done"); indStep2.getStyleClass().add("step-done"); indStep3.getStyleClass().add("step-active"); }
    }

    private void resetWizard() {
        clienteActual = null;
        vehiculoActual = null;
        tarifaActual = null;
        txtCedula.clear(); limpiarFormCliente(true);
        txtPlaca.clear(); cmbTipo.setValue(null); cmbTipo.setDisable(false);
        txtModelo.clear(); txtModelo.setEditable(true);
        lblVehiculoEstado.setText("");
        txtNotas.clear(); dpFecha.setValue(LocalDate.now()); cmbHora.setValue("08:00");
        mostrarPaso(1);
    }

    private void limpiarFormCliente(boolean incluirCedula) {
        if (incluirCedula) txtCedula.clear();
        txtNombreCliente.clear(); txtTelefono.clear();
        txtCorreoCliente.clear(); txtDireccion.clear();
    }

    private void mostrarError(String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error"); alert.setHeaderText(null); alert.setContentText(msg);
        alert.showAndWait();
    }

    private void mostrarInfo(String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Información"); alert.setHeaderText(null); alert.setContentText(msg);
        alert.showAndWait();
    }
}
