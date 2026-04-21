package com.cda.app.service;

import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

public class WhatsAppService {

    private final boolean habilitado;
    private final String  instanceId;
    private final String  token;
    private final HttpClient http = HttpClient.newHttpClient();

    public WhatsAppService() {
        Properties cfg = new Properties();
        try (InputStream is = getClass().getClassLoader()
                .getResourceAsStream("recordatorios.properties")) {
            if (is != null) cfg.load(is);
        } catch (Exception ignored) {}

        habilitado = Boolean.parseBoolean(cfg.getProperty("whatsapp.habilitado", "false"));
        instanceId = cfg.getProperty("whatsapp.instance_id", "");
        token      = cfg.getProperty("whatsapp.token", "");
    }

    public boolean isHabilitado() { return habilitado && !instanceId.isBlank() && !token.isBlank(); }

    /** Envia mensaje via UltraMsg API. telefono debe incluir codigo de pais, ej: 573001234567 */
    public boolean enviar(String telefono, String mensaje) {
        if (!isHabilitado() || telefono == null || telefono.isBlank()) return false;
        try {
            String numero = telefono.replaceAll("[^0-9]", "");
            if (!numero.startsWith("57")) numero = "57" + numero;

            String body = "token=" + URLEncoder.encode(token, StandardCharsets.UTF_8)
                + "&to="      + URLEncoder.encode(numero, StandardCharsets.UTF_8)
                + "&body="    + URLEncoder.encode(mensaje, StandardCharsets.UTF_8);

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.ultramsg.com/" + instanceId + "/messages/chat"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() == 200 && response.body().contains("\"sent\":\"true\"");
        } catch (Exception e) {
            System.err.println("[WhatsAppService] Error enviando a " + telefono + ": " + e.getMessage());
            return false;
        }
    }
}
