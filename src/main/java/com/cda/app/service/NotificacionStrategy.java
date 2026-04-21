package com.cda.app.service;

// Patron de diseno: Strategy
// Define el contrato comun para cualquier canal de notificacion.
// Permite agregar nuevos canales (SMS, push, etc.) sin modificar el codigo existente.
public interface NotificacionStrategy {

    /** Envia el contenido al destino indicado (correo o telefono). */
    boolean enviar(String destino, String contenido);

    /** Indica si el canal esta correctamente configurado y activo. */
    boolean isHabilitado();
}
