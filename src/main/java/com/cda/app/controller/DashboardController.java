package com.cda.app.controller;

import com.cda.app.dao.CitaDAO;
import com.cda.app.dao.VehiculoDAO;
import com.cda.app.util.SessionManager;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

public class DashboardController {

    @FXML private Label lblFecha;
    @FXML private Label lblUsuarioBienvenida;
    @FXML private Label lblIngresos;
    @FXML private Label lblCitasHoy;
    @FXML private Label lblTotalVehiculos;
    @FXML private Label lblClientesAtendidos;
    @FXML private Label lblCitasPendientes;
    @FXML private Label lblPromedioIngreso;
    @FXML private Label lblTecnoVencidas;
    @FXML private Label lblTecnoPorVencer;
    @FXML private Label lblTecnoVigentes;
    @FXML private Label lblTecnoSinDatos;
    @FXML private BarChart<String, Number> chartVehiculos;

    private final CitaDAO      citaDAO      = new CitaDAO();
    private final VehiculoDAO  vehiculoDAO  = new VehiculoDAO();
    private final NumberFormat moneda       = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO"));

    @FXML
    public void initialize() {
        LocalDate hoy = LocalDate.now();
        lblFecha.setText(hoy.format(DateTimeFormatter.ofPattern(
            "EEEE, d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-CO"))));
        lblUsuarioBienvenida.setText("Bienvenido, " +
            SessionManager.getInstance().getCurrentUser().getNombre());

        cargarMetricas(hoy);
        cargarTecnomecanica();
        cargarGrafico(hoy);
    }

    private void cargarMetricas(LocalDate hoy) {
        try {
            BigDecimal ingresos    = citaDAO.getIngresosDelDia(hoy);
            int citasHoy           = citaDAO.countCitasHoy(hoy);
            int clientesAtendidos  = citaDAO.countClientesAtendidosHoy(hoy);
            int pendientes         = citaDAO.countCitasPendientes();
            BigDecimal promedioRaw = citaDAO.getPromedioIngresoPorVehiculo(hoy);
            BigDecimal promedio    = promedioRaw != null
                ? promedioRaw.setScale(0, RoundingMode.HALF_UP) : BigDecimal.ZERO;

            Map<String, Integer> tipos = citaDAO.getVehiculosPorTipo(hoy);
            int totalVehiculos = tipos.values().stream().mapToInt(Integer::intValue).sum();

            lblIngresos.setText("$ " + moneda.format(ingresos));
            lblCitasHoy.setText(String.valueOf(citasHoy));
            lblTotalVehiculos.setText(String.valueOf(totalVehiculos));
            lblClientesAtendidos.setText(String.valueOf(clientesAtendidos));
            lblCitasPendientes.setText(String.valueOf(pendientes));
            lblPromedioIngreso.setText("$ " + moneda.format(promedio));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void cargarTecnomecanica() {
        try {
            lblTecnoVencidas.setText(String.valueOf(vehiculoDAO.countByEstadoTecno("vencida")));
            lblTecnoPorVencer.setText(String.valueOf(vehiculoDAO.countByEstadoTecno("por_vencer")));
            lblTecnoVigentes.setText(String.valueOf(vehiculoDAO.countByEstadoTecno("vigente")));
            lblTecnoSinDatos.setText(String.valueOf(vehiculoDAO.countByEstadoTecno("sin_datos")));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void cargarGrafico(LocalDate hoy) {
        try {
            Map<String, Integer> tipos = citaDAO.getVehiculosPorTipo(hoy);
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Vehiculos hoy");
            for (String tipo : new String[]{"moto", "particular", "publico", "carga_ligera"}) {
                series.getData().add(new XYChart.Data<>(tipo, tipos.getOrDefault(tipo, 0)));
            }
            chartVehiculos.getData().clear();
            chartVehiculos.getData().add(series);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
