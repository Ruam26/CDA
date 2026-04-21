package com.cda.app.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Tarifa {
    private int id;
    private String tipo;
    private int modeloDesde;
    private int modeloHasta;
    private BigDecimal costo;
    private LocalDate vigenteDesde;
    private LocalDate vigenteHasta;
    private boolean activa;

    public Tarifa() {}

    public Tarifa(int id, String tipo, int modeloDesde, int modeloHasta,
                  BigDecimal costo, LocalDate vigenteDesde, LocalDate vigenteHasta, boolean activa) {
        this.id = id;
        this.tipo = tipo;
        this.modeloDesde = modeloDesde;
        this.modeloHasta = modeloHasta;
        this.costo = costo;
        this.vigenteDesde = vigenteDesde;
        this.vigenteHasta = vigenteHasta;
        this.activa = activa;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public int getModeloDesde() { return modeloDesde; }
    public void setModeloDesde(int modeloDesde) { this.modeloDesde = modeloDesde; }

    public int getModeloHasta() { return modeloHasta; }
    public void setModeloHasta(int modeloHasta) { this.modeloHasta = modeloHasta; }

    public BigDecimal getCosto() { return costo; }
    public void setCosto(BigDecimal costo) { this.costo = costo; }

    public LocalDate getVigenteDesde() { return vigenteDesde; }
    public void setVigenteDesde(LocalDate vigenteDesde) { this.vigenteDesde = vigenteDesde; }

    public LocalDate getVigenteHasta() { return vigenteHasta; }
    public void setVigenteHasta(LocalDate vigenteHasta) { this.vigenteHasta = vigenteHasta; }

    public boolean isActiva() { return activa; }
    public void setActiva(boolean activa) { this.activa = activa; }

    @Override
    public String toString() {
        return tipo + " " + modeloDesde + "-" + modeloHasta + " $" + costo;
    }
}
