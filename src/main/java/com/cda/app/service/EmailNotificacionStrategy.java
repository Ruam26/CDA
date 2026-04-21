package com.cda.app.service;

// Patron de diseno: Strategy — implementacion concreta para correo electronico
public class EmailNotificacionStrategy implements NotificacionStrategy {

    private final EmailService emailService;
    private final String       asunto;

    public EmailNotificacionStrategy(String asunto) {
        this.emailService = new EmailService();
        this.asunto       = asunto;
    }

    @Override
    public boolean enviar(String destino, String contenido) {
        return emailService.enviar(destino, asunto, contenido);
    }

    @Override
    public boolean isHabilitado() {
        return emailService.isHabilitado();
    }
}
