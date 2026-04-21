package com.cda.app.model;

import java.time.LocalDateTime;

public class RecordatorioLog {

    public enum Tipo { tecno_por_vencer, tecno_vencida, cita }

    private int           id;
    private Tipo          tipo;
    private Integer       vehiculoId;
    private Integer       citaId;
    private int           clienteId;
    private String        mesAnio;       // YYYY-MM — clave de deduplicacion
    private boolean       emailEnviado;
    private boolean       whatsappEnviado;
    private LocalDateTime enviadoEn;
    // display
    private String        clienteNombre;
    private String        detalle;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public Tipo getTipo() { return tipo; }
    public void setTipo(Tipo tipo) { this.tipo = tipo; }

    public Integer getVehiculoId() { return vehiculoId; }
    public void setVehiculoId(Integer vehiculoId) { this.vehiculoId = vehiculoId; }

    public Integer getCitaId() { return citaId; }
    public void setCitaId(Integer citaId) { this.citaId = citaId; }

    public int getClienteId() { return clienteId; }
    public void setClienteId(int clienteId) { this.clienteId = clienteId; }

    public String getMesAnio() { return mesAnio; }
    public void setMesAnio(String mesAnio) { this.mesAnio = mesAnio; }

    public boolean isEmailEnviado() { return emailEnviado; }
    public void setEmailEnviado(boolean emailEnviado) { this.emailEnviado = emailEnviado; }

    public boolean isWhatsappEnviado() { return whatsappEnviado; }
    public void setWhatsappEnviado(boolean whatsappEnviado) { this.whatsappEnviado = whatsappEnviado; }

    public LocalDateTime getEnviadoEn() { return enviadoEn; }
    public void setEnviadoEn(LocalDateTime enviadoEn) { this.enviadoEn = enviadoEn; }

    public String getClienteNombre() { return clienteNombre; }
    public void setClienteNombre(String clienteNombre) { this.clienteNombre = clienteNombre; }

    public String getDetalle() { return detalle; }
    public void setDetalle(String detalle) { this.detalle = detalle; }

    // Patron de diseno: Builder
    // Permite construir un RecordatorioLog paso a paso con codigo legible,
    // evitando constructores con muchos parametros.
    public static class Builder {
        private final RecordatorioLog log = new RecordatorioLog();

        public Builder tipo(Tipo tipo)                   { log.tipo = tipo;                     return this; }
        public Builder vehiculoId(Integer vehiculoId)    { log.vehiculoId = vehiculoId;         return this; }
        public Builder citaId(Integer citaId)            { log.citaId = citaId;                 return this; }
        public Builder clienteId(int clienteId)          { log.clienteId = clienteId;           return this; }
        public Builder mesAnio(String mesAnio)           { log.mesAnio = mesAnio;               return this; }
        public Builder emailEnviado(boolean email)       { log.emailEnviado = email;            return this; }
        public Builder whatsappEnviado(boolean wa)       { log.whatsappEnviado = wa;            return this; }
        public Builder enviadoEn(LocalDateTime enviadoEn){ log.enviadoEn = enviadoEn;           return this; }

        public RecordatorioLog build() { return log; }
    }
}
