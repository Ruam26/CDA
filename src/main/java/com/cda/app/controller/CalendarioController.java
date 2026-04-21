package com.cda.app.controller;

import com.cda.app.dao.CitaDAO;
import com.cda.app.model.Cita;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class CalendarioController {

    @FXML private TextField           txtFiltroCedula;
    @FXML private DatePicker          dpFiltroFecha;
    @FXML private ComboBox<String>    cmbFiltroEstado;
    @FXML private TableView<Cita>     tableCitas;
    @FXML private TableColumn<Cita, String> colFecha;
    @FXML private TableColumn<Cita, String> colCedula;
    @FXML private TableColumn<Cita, String> colCliente;
    @FXML private TableColumn<Cita, String> colPlaca;
    @FXML private TableColumn<Cita, String> colTipo;
    @FXML private TableColumn<Cita, String> colEstado;
    @FXML private TableColumn<Cita, String> colCosto;
    @FXML private Label lblTotal;

    private final CitaDAO citaDAO = new CitaDAO();
    private final DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final NumberFormat moneda = NumberFormat.getNumberInstance(new Locale("es", "CO"));

    @FXML
    public void initialize() {
        cmbFiltroEstado.getItems().addAll("todos", "agendada", "en_proceso", "completada", "cancelada");
        cmbFiltroEstado.setValue("agendada");
        dpFiltroFecha.setValue(LocalDate.now());

        configurarColumnas();
        cargarPorEstado();

        tableCitas.setRowFactory(tv -> {
            TableRow<Cita> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty())
                    abrirDialogoCambioEstado(row.getItem());
            });
            return row;
        });
    }

    @FXML
    void onBuscarCedula() {
        String cedula = txtFiltroCedula.getText().trim();
        if (cedula.isEmpty()) {
            alerta("Ingresa una cédula para buscar.");
            return;
        }
        try {
            List<Cita> citas = citaDAO.findByCedula(cedula, cmbFiltroEstado.getValue());
            mostrarCitas(citas);
        } catch (SQLException e) {
            alerta("Error al buscar: " + e.getMessage());
        }
    }

    @FXML
    void onFiltrarFecha() {
        txtFiltroCedula.clear();
        try {
            LocalDate fecha = dpFiltroFecha.getValue();
            String estado = cmbFiltroEstado.getValue();
            List<Cita> citas = citaDAO.findByFechaAndEstado(fecha, estado);
            mostrarCitas(citas);
        } catch (SQLException e) {
            alerta("Error al filtrar: " + e.getMessage());
        }
    }

    @FXML
    void onHoy() {
        txtFiltroCedula.clear();
        dpFiltroFecha.setValue(LocalDate.now());
        onFiltrarFecha();
    }

    @FXML
    void onCambiarEstado() {
        Cita sel = tableCitas.getSelectionModel().getSelectedItem();
        if (sel == null) { alerta("Seleccione una cita de la tabla."); return; }
        abrirDialogoCambioEstado(sel);
    }

    @FXML
    void onCancelarCita() {
        Cita sel = tableCitas.getSelectionModel().getSelectedItem();
        if (sel == null) { alerta("Seleccione una cita."); return; }
        if ("cancelada".equals(sel.getEstado())) { alerta("La cita ya está cancelada."); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
            "¿Cancelar la cita de " + sel.getClienteNombre() + "?",
            ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Cancelar cita");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                try {
                    citaDAO.actualizarEstado(sel.getId(), "cancelada");
                    refresh();
                } catch (SQLException e) {
                    alerta("Error: " + e.getMessage());
                }
            }
        });
    }

    @FXML
    void onEliminarCita() {
        Cita sel = tableCitas.getSelectionModel().getSelectedItem();
        if (sel == null) { alerta("Seleccione una cita."); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
            "¿Eliminar permanentemente la cita de " + sel.getClienteNombre() + "?",
            ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Eliminar cita");
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.YES) {
            try {
                citaDAO.eliminar(sel.getId());
                refresh();
            } catch (SQLException e) {
                alerta("Error eliminando cita: " + e.getMessage());
            }
        }
    }

    private void abrirDialogoCambioEstado(Cita cita) {
        ChoiceDialog<String> dialog = new ChoiceDialog<>(cita.getEstado(),
            "agendada", "en_proceso", "completada", "cancelada");
        dialog.setTitle("Cambiar estado");
        dialog.setHeaderText(cita.getClienteNombre() + " – " + cita.getVehiculoPlaca());
        dialog.setContentText("Nuevo estado:");
        dialog.showAndWait().ifPresent(nuevoEstado -> {
            try {
                citaDAO.actualizarEstado(cita.getId(), nuevoEstado);
                refresh();
            } catch (SQLException e) {
                alerta("Error: " + e.getMessage());
            }
        });
    }

    private void cargarPorEstado() {
        try {
            mostrarCitas(citaDAO.findByEstado(cmbFiltroEstado.getValue()));
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void refresh() {
        String cedula = txtFiltroCedula.getText().trim();
        if (!cedula.isEmpty()) onBuscarCedula();
        else onFiltrarFecha();
    }

    private void mostrarCitas(List<Cita> citas) {
        tableCitas.setItems(FXCollections.observableArrayList(citas));
        BigDecimal total = citas.stream()
            .filter(c -> "completada".equals(c.getEstado()))
            .map(c -> c.getCosto() != null ? c.getCosto() : BigDecimal.ZERO)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        lblTotal.setText("Ingresos completadas: $ " + moneda.format(total));
    }

    private void configurarColumnas() {
        colFecha.setCellValueFactory(d ->
            new SimpleStringProperty(d.getValue().getFecha().format(fmt)));
        colCedula.setCellValueFactory(new PropertyValueFactory<>("clienteCedula"));
        colCliente.setCellValueFactory(new PropertyValueFactory<>("clienteNombre"));
        colPlaca.setCellValueFactory(new PropertyValueFactory<>("vehiculoPlaca"));
        colTipo.setCellValueFactory(new PropertyValueFactory<>("vehiculoTipo"));
        colEstado.setCellValueFactory(new PropertyValueFactory<>("estado"));
        colEstado.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                String color = switch (item) {
                    case "agendada"   -> "#F3A800";
                    case "en_proceso" -> "#4fc3f7";
                    case "completada" -> "#66bb6a";
                    case "cancelada"  -> "#ef5350";
                    default           -> "#ffffff";
                };
                setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold;");
            }
        });
        colCosto.setCellValueFactory(d -> {
            BigDecimal costo = d.getValue().getCosto();
            return new SimpleStringProperty(costo != null ? "$ " + moneda.format(costo) : "-");
        });
    }

    private void alerta(String msg) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Atención");
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
