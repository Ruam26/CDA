package com.cda.app.model;

import java.time.LocalDate;

public class Vehiculo {
    private int id;
    private int clienteId;
    private String placa;
    private String tipo;
    private int modelo;
    private LocalDate fechaInicioTecno;
    private LocalDate fechaVencimiento;
    // denormalized
    private String clienteNombre;
    private String clienteCedula;

    public Vehiculo() {}

    public Vehiculo(int id, int clienteId, String placa, String tipo, int modelo) {
        this.id = id; this.clienteId = clienteId; this.placa = placa;
        this.tipo = tipo; this.modelo = modelo;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getClienteId() { return clienteId; }
    public void setClienteId(int clienteId) { this.clienteId = clienteId; }

    public String getPlaca() { return placa; }
    public void setPlaca(String placa) { this.placa = placa; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public int getModelo() { return modelo; }
    public void setModelo(int modelo) { this.modelo = modelo; }

    public LocalDate getFechaInicioTecno() { return fechaInicioTecno; }
    public void setFechaInicioTecno(LocalDate fechaInicioTecno) { this.fechaInicioTecno = fechaInicioTecno; }

    public LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public void setFechaVencimiento(LocalDate fechaVencimiento) { this.fechaVencimiento = fechaVencimiento; }

    public String getClienteNombre() { return clienteNombre; }
    public void setClienteNombre(String clienteNombre) { this.clienteNombre = clienteNombre; }

    public String getClienteCedula() { return clienteCedula; }
    public void setClienteCedula(String clienteCedula) { this.clienteCedula = clienteCedula; }

    @Override
    public String toString() { return placa + " (" + tipo + " " + modelo + ")"; }
}
