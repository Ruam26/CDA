package com.cda.app.service;

import com.cda.app.dao.TarifaDAO;
import com.cda.app.model.Tarifa;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Optional;

public class TarifaService {

    private final TarifaDAO tarifaDAO = new TarifaDAO();

    /**
     * Busca y retorna el costo de la tarifa vigente para un tipo de vehículo y año de modelo.
     * Retorna BigDecimal.ZERO si no hay tarifa configurada.
     */
    public BigDecimal calcularCosto(String tipo, int modelo) {
        try {
            Optional<Tarifa> tarifa = tarifaDAO.findByTipoAndModelo(tipo, modelo);
            return tarifa.map(Tarifa::getCosto).orElse(BigDecimal.ZERO);
        } catch (SQLException e) {
            e.printStackTrace();
            return BigDecimal.ZERO;
        }
    }

    /**
     * Retorna la tarifa completa (para guardar el tarifa_id en la cita).
     */
    public Optional<Tarifa> getTarifa(String tipo, int modelo) {
        try {
            return tarifaDAO.findByTipoAndModelo(tipo, modelo);
        } catch (SQLException e) {
            e.printStackTrace();
            return Optional.empty();
        }
    }
}
