package com.cda.app.controller;

import com.cda.app.dao.VehiculoDAO;
import com.cda.app.model.Vehiculo;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class VehiculosController {

    @FXML private TextField           txtBuscarPlaca;
    @FXML private TextField           txtBuscarCedula;
    @FXML private ComboBox<String>    cmbEstadoTecno;
    @FXML private Label               lblConteo;

    @FXML private javafx.scene.layout.HBox panelEdicion;
    @FXML private Label      lblVehiculoSel;
    @FXML private DatePicker dpInicioTecno;
    @FXML private Label      lblVencimientoCalc;

    @FXML private TableView<Vehiculo>             tableVehiculos;
    @FXML private TableColumn<Vehiculo, String>   colPlaca;
    @FXML private TableColumn<Vehiculo, String>   colTipo;
    @FXML private TableColumn<Vehiculo, String>   colModelo;
    @FXML private TableColumn<Vehiculo, String>   colCedula;
    @FXML private TableColumn<Vehiculo, String>   colCliente;
    @FXML private TableColumn<Vehiculo, String>   colInicioTecno;
    @FXML private TableColumn<Vehiculo, String>   colVencimiento;
    @FXML private TableColumn<Vehiculo, String>   colEstadoTecno;

    private final VehiculoDAO vehiculoDAO = new VehiculoDAO();
    private final DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private Vehiculo vehiculoEnEdicion;

    @FXML
    public void initialize() {
        cmbEstadoTecno.getItems().addAll(
            "Todos", "Vigente", "Por vencer", "Vencida", "Sin registrar");
        cmbEstadoTecno.setValue("Todos");

        configurarColumnas();
        cargarTodos();

        dpInicioTecno.valueProperty().addListener((obs, old, nv) -> {
            if (nv != null)
                lblVencimientoCalc.setText("Vence: " + nv.plusDays(365).format(fmt));
            else
                lblVencimientoCalc.setText("Vence: -");
        });

        tableVehiculos.getSelectionModel().selectedItemProperty().addListener((obs, old, nv) -> {
            if (nv != null) abrirEdicion(nv);
        });
    }

    @FXML
    void onBuscar() {
        String placa  = txtBuscarPlaca.getText().trim();
        String cedula = txtBuscarCedula.getText().trim();
        String estado = cmbEstadoTecno.getValue();
        try {
            List<Vehiculo> lista;
            if (!placa.isEmpty()) {
                lista = vehiculoDAO.searchByPlaca(placa);
                lista = filtrarPorEstado(lista, estado);
            } else if (!cedula.isEmpty()) {
                lista = vehiculoDAO.searchByCedula(cedula);
                lista = filtrarPorEstado(lista, estado);
            } else if (!"Todos".equals(estado)) {
                lista = vehiculoDAO.findByEstadoTecno(estadoKey(estado));
            } else {
                lista = vehiculoDAO.findAll();
            }
            mostrar(lista);
        } catch (SQLException e) {
            alerta("Error al buscar: " + e.getMessage());
        }
    }

    @FXML
    void onTodos() {
        txtBuscarPlaca.clear();
        txtBuscarCedula.clear();
        cmbEstadoTecno.setValue("Todos");
        cargarTodos();
    }

    private String estadoKey(String label) {
        return switch (label) {
            case "Vencida"       -> "vencida";
            case "Por vencer"    -> "por_vencer";
            case "Vigente"       -> "vigente";
            default              -> "sin_datos";
        };
    }

    private List<Vehiculo> filtrarPorEstado(List<Vehiculo> lista, String estado) {
        if ("Todos".equals(estado)) return lista;
        java.time.LocalDate hoy = java.time.LocalDate.now();
        return lista.stream().filter(v -> {
            java.time.LocalDate vence = v.getFechaVencimiento();
            return switch (estado) {
                case "Vencida"    -> vence != null && vence.isBefore(hoy);
                case "Por vencer" -> vence != null && !vence.isBefore(hoy) && vence.isBefore(hoy.plusDays(30));
                case "Vigente"    -> vence != null && !vence.isBefore(hoy.plusDays(30));
                default           -> v.getFechaInicioTecno() == null;
            };
        }).collect(java.util.stream.Collectors.toList());
    }

    @FXML
    void onGuardarFecha() {
        if (vehiculoEnEdicion == null) return;
        LocalDate inicio = dpInicioTecno.getValue();
        if (inicio == null) { alerta("Selecciona una fecha de inicio."); return; }
        try {
            vehiculoDAO.actualizarFechasTecno(vehiculoEnEdicion.getId(), inicio);
            cerrarEdicion();
            cargarTodos();
        } catch (SQLException e) {
            alerta("Error al guardar: " + e.getMessage());
        }
    }

    @FXML
    void onCancelarEdicion() { cerrarEdicion(); }

    private void abrirEdicion(Vehiculo v) {
        vehiculoEnEdicion = v;
        lblVehiculoSel.setText(v.getPlaca() + " - " + v.getTipo() + " " + v.getModelo());
        dpInicioTecno.setValue(v.getFechaInicioTecno());
        if (v.getFechaVencimiento() != null)
            lblVencimientoCalc.setText("Vence: " + v.getFechaVencimiento().format(fmt));
        else
            lblVencimientoCalc.setText("Vence: -");
        panelEdicion.setVisible(true);
        panelEdicion.setManaged(true);
    }

    private void cerrarEdicion() {
        vehiculoEnEdicion = null;
        panelEdicion.setVisible(false);
        panelEdicion.setManaged(false);
        tableVehiculos.getSelectionModel().clearSelection();
    }

    private void cargarTodos() {
        try { mostrar(vehiculoDAO.findAll()); }
        catch (SQLException e) { alerta("Error cargando vehiculos: " + e.getMessage()); }
    }

    private void mostrar(List<Vehiculo> lista) {
        tableVehiculos.setItems(FXCollections.observableArrayList(lista));
        lblConteo.setText(lista.size() + " vehiculo(s)");
    }

    private void configurarColumnas() {
        colPlaca.setCellValueFactory(new PropertyValueFactory<>("placa"));
        colTipo.setCellValueFactory(new PropertyValueFactory<>("tipo"));
        colModelo.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getModelo())));
        colCedula.setCellValueFactory(new PropertyValueFactory<>("clienteCedula"));
        colCliente.setCellValueFactory(new PropertyValueFactory<>("clienteNombre"));

        colInicioTecno.setCellValueFactory(d -> {
            LocalDate f = d.getValue().getFechaInicioTecno();
            return new SimpleStringProperty(f != null ? f.format(fmt) : "Sin registrar");
        });
        colVencimiento.setCellValueFactory(d -> {
            LocalDate f = d.getValue().getFechaVencimiento();
            return new SimpleStringProperty(f != null ? f.format(fmt) : "-");
        });

        colEstadoTecno.setCellValueFactory(d -> {
            LocalDate vence = d.getValue().getFechaVencimiento();
            if (vence == null) return new SimpleStringProperty("Sin datos");
            LocalDate hoy = LocalDate.now();
            if (vence.isBefore(hoy)) return new SimpleStringProperty("Vencida");
            if (vence.isBefore(hoy.plusDays(30))) return new SimpleStringProperty("Por vencer");
            return new SimpleStringProperty("Vigente");
        });

        colEstadoTecno.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                String color = switch (item) {
                    case "Vigente"    -> "#66bb6a";
                    case "Por vencer" -> "#F3A800";
                    case "Vencida"    -> "#ef5350";
                    default           -> "#aaaaaa";
                };
                setStyle("-fx-text-fill:" + color + ";-fx-font-weight:bold;");
            }
        });
    }

    private void alerta(String msg) {
        Alert a = new Alert(Alert.AlertType.WARNING);
        a.setTitle("Atencion"); a.setHeaderText(null); a.setContentText(msg);
        a.showAndWait();
    }
}
