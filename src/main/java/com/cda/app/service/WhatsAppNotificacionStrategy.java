package com.cda.app.service;

// Patron de diseno: Strategy — implementacion concreta para WhatsApp (UltraMsg)
public class WhatsAppNotificacionStrategy implements NotificacionStrategy {

    private final WhatsAppService whatsAppService;

    public WhatsAppNotificacionStrategy() {
        this.whatsAppService = new WhatsAppService();
    }

    @Override
    public boolean enviar(String destino, String contenido) {
        return whatsAppService.enviar(destino, contenido);
    }

    @Override
    public boolean isHabilitado() {
        return whatsAppService.isHabilitado();
    }
}
