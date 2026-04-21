package com.cda.app.service;

import javax.mail.*;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import java.io.InputStream;
import java.util.Properties;

public class EmailService {

    private final boolean habilitado;
    private final String  host;
    private final int     port;
    private final String  usuario;
    private final String  password;
    private final String  nombreRemitente;

    public EmailService() {
        Properties cfg = new Properties();
        try (InputStream is = getClass().getClassLoader()
                .getResourceAsStream("recordatorios.properties")) {
            if (is != null) cfg.load(is);
        } catch (Exception ignored) {}

        habilitado      = Boolean.parseBoolean(cfg.getProperty("smtp.habilitado", "false"));
        host            = cfg.getProperty("smtp.host", "smtp.gmail.com");
        port            = Integer.parseInt(cfg.getProperty("smtp.port", "587"));
        usuario         = cfg.getProperty("smtp.usuario", "");
        password        = cfg.getProperty("smtp.password", "");
        nombreRemitente = cfg.getProperty("smtp.nombre.remitente", "CDA Scooters");
    }

    public boolean isHabilitado() { return habilitado && !usuario.isBlank(); }

    public boolean enviar(String destinatario, String asunto, String cuerpo) {
        if (!isHabilitado() || destinatario == null || destinatario.isBlank()) return false;
        try {
            Properties props = new Properties();
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.host", host);
            props.put("mail.smtp.port", String.valueOf(port));

            Session session = Session.getInstance(props, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(usuario, password);
                }
            });

            Message msg = new MimeMessage(session);
            msg.setFrom(new InternetAddress(usuario, nombreRemitente));
            msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destinatario));
            msg.setSubject(asunto);
            msg.setContent(cuerpo, "text/html; charset=UTF-8");
            Transport.send(msg);
            return true;
        } catch (Exception e) {
            System.err.println("[EmailService] Error enviando a " + destinatario + ": " + e.getMessage());
            return false;
        }
    }
}
