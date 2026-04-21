package com.cda.app.controller;

import com.cda.app.dao.TarifaDAO;
import com.cda.app.model.Rol;
import com.cda.app.model.Tarifa;
import com.cda.app.util.SessionManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;

public class TarifasController {

    @FXML private TableView<Tarifa>              tableTarifas;
    @FXML private TableColumn<Tarifa, String>    colTipo;
    @FXML private TableColumn<Tarifa, Integer>   colDesde;
    @FXML private TableColumn<Tarifa, Integer>   colHasta;
    @FXML private TableColumn<Tarifa, BigDecimal> colCosto;
    @FXML private TableColumn<Tarifa, String>    colVigencia;
    @FXML private TableColumn<Tarifa, Boolean>   colActiva;

    @FXML private HBox botonesAdmin;
    @FXML private VBox formTarifa;

    // Formulario
    @FXML private ComboBox<String> cmbTipoForm;
    @FXML private TextField txtDesde;
    @FXML private TextField txtHasta;
    @FXML private TextField txtCosto;
    @FXML private DatePicker dpVigenteDesde;
    @FXML private DatePicker dpVigenteHasta;
    @FXML private Label lblFormTitle;

    private final TarifaDAO tarifaDAO = new TarifaDAO();
    private Tarifa tarifaEditando = null;

    @FXML
    public void initialize() {
        boolean esAdmin = SessionManager.getInstance().isAdmin();
        botonesAdmin.setVisible(esAdmin); botonesAdmin.setManaged(esAdmin);
        formTarifa.setVisible(false); formTarifa.setManaged(false);

        cmbTipoForm.getItems().addAll("moto", "particular", "publico", "carga_ligera");
        dpVigenteDesde.setValue(LocalDate.now());

        configurarColumnas();
        cargarTarifas();
    }

    @FXML
    void onNueva() {
        tarifaEditando = null;
        lblFormTitle.setText("Nueva Tarifa");
        limpiarForm();
        mostrarForm(true);
    }

    @FXML
    void onEditar() {
        Tarifa sel = tableTarifas.getSelectionModel().getSelectedItem();
        if (sel == null) { alerta("Seleccione una tarifa."); return; }
        tarifaEditando = sel;
        lblFormTitle.setText("Editar Tarifa");
        cmbTipoForm.setValue(sel.getTipo());
        txtDesde.setText(String.valueOf(sel.getModeloDesde()));
        txtHasta.setText(String.valueOf(sel.getModeloHasta()));
        txtCosto.setText(sel.getCosto().toPlainString());
        dpVigenteDesde.setValue(sel.getVigenteDesde());
        dpVigenteHasta.setValue(sel.getVigenteHasta());
        mostrarForm(true);
    }

    @FXML
    void onEliminar() {
        Tarifa sel = tableTarifas.getSelectionModel().getSelectedItem();
        if (sel == null) { alerta("Seleccione una tarifa."); return; }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
            "¿Desactivar la tarifa seleccionada?", ButtonType.YES, ButtonType.NO);
        Optional<ButtonType> r = confirm.showAndWait();
        if (r.isPresent() && r.get() == ButtonType.YES) {
            try { tarifaDAO.eliminar(sel.getId()); cargarTarifas(); }
            catch (SQLException e) { alerta("Error: " + e.getMessage()); }
        }
    }

    @FXML
    void onGuardarTarifa() {
        if (!validarForm()) return;
        try {
            Tarifa t = tarifaEditando != null ? tarifaEditando : new Tarifa();
            t.setTipo(cmbTipoForm.getValue());
            t.setModeloDesde(Integer.parseInt(txtDesde.getText().trim()));
            t.setModeloHasta(Integer.parseInt(txtHasta.getText().trim()));
            t.setCosto(new BigDecimal(txtCosto.getText().trim().replace(",", ".")));
            t.setVigenteDesde(dpVigenteDesde.getValue());
            t.setVigenteHasta(dpVigenteHasta.getValue());
            t.setActiva(true);

            if (tarifaEditando == null) tarifaDAO.crear(t);
            else tarifaDAO.actualizar(t);

            cargarTarifas();
            mostrarForm(false);
        } catch (SQLException e) { alerta("Error guardando tarifa: " + e.getMessage()); }
    }

    @FXML
    void onCancelarForm() { mostrarForm(false); }

    private boolean validarForm() {
        if (cmbTipoForm.getValue() == null) { alerta("Seleccione el tipo."); return false; }
        try {
            int desde = Integer.parseInt(txtDesde.getText().trim());
            int hasta = Integer.parseInt(txtHasta.getText().trim());
            if (desde > hasta) { alerta("El año 'Desde' debe ser menor o igual a 'Hasta'."); return false; }
        } catch (NumberFormatException e) { alerta("Los años deben ser numéricos."); return false; }
        try { new BigDecimal(txtCosto.getText().trim().replace(",", ".")); }
        catch (NumberFormatException e) { alerta("El costo debe ser numérico."); return false; }
        if (dpVigenteDesde.getValue() == null) { alerta("Indique la fecha de vigencia."); return false; }
        return true;
    }

    private void cargarTarifas() {
        try { tableTarifas.setItems(FXCollections.observableArrayList(tarifaDAO.findAll())); }
        catch (SQLException e) { e.printStackTrace(); }
    }

    private void configurarColumnas() {
        colTipo.setCellValueFactory(new PropertyValueFactory<>("tipo"));
        colDesde.setCellValueFactory(new PropertyValueFactory<>("modeloDesde"));
        colHasta.setCellValueFactory(new PropertyValueFactory<>("modeloHasta"));
        colCosto.setCellValueFactory(new PropertyValueFactory<>("costo"));
        colVigencia.setCellValueFactory(d -> {
            Tarifa t = d.getValue();
            String txt = t.getVigenteDesde().toString();
            if (t.getVigenteHasta() != null) txt += " → " + t.getVigenteHasta();
            return new SimpleStringProperty(txt);
        });
        colActiva.setCellValueFactory(new PropertyValueFactory<>("activa"));
        colActiva.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); return; }
                setText(item ? "Activa" : "Inactiva");
                setStyle(item ? "-fx-text-fill: #66bb6a;" : "-fx-text-fill: #ef5350;");
            }
        });
    }

    private void mostrarForm(boolean visible) {
        formTarifa.setVisible(visible); formTarifa.setManaged(visible);
    }

    private void limpiarForm() {
        cmbTipoForm.setValue(null); txtDesde.clear(); txtHasta.clear();
        txtCosto.clear(); dpVigenteDesde.setValue(LocalDate.now()); dpVigenteHasta.setValue(null);
    }

    private void alerta(String msg) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Atención"); alert.setHeaderText(null); alert.setContentText(msg);
        alert.showAndWait();
    }
}
