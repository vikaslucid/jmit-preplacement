package com.jmit.preplacement.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jmit.preplacement.config.AppProperties;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WhatsApp Cloud API client: POST {apiBase}/{phoneNumberId}/messages with a template message.
 * A business can start a conversation only with an approved template, which is why a template name is required.
 */
public class CloudApiWhatsAppSender implements WhatsAppSender {

    private static final Logger log = LoggerFactory.getLogger(CloudApiWhatsAppSender.class);

    private final AppProperties.WhatsApp cfg;
    private final ObjectMapper json;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    public CloudApiWhatsAppSender(AppProperties.WhatsApp cfg, ObjectMapper json) {
        this.cfg = cfg;
        this.json = json;
    }

    @Override
    public Status send(String phone, String studentName) {
        try {
            Map<String, Object> body = Map.of(
                    "messaging_product", "whatsapp",
                    "to", phone,
                    "type", "template",
                    "template", Map.of(
                            "name", cfg.template(),
                            "language", Map.of("code", cfg.language()),
                            "components", List.of(Map.of(
                                    "type", "body",
                                    "parameters", List.of(Map.of("type", "text", "text", studentName))))));
            HttpRequest req = HttpRequest.newBuilder(URI.create(cfg.apiBase() + "/" + cfg.phoneNumberId() + "/messages"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Authorization", "Bearer " + cfg.token())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)))
                    .build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() / 100 == 2) {
                return Status.SENT;
            }
            log.warn("WhatsApp send failed: HTTP {} {}", res.statusCode(), res.body());
            return Status.FAILED;
        } catch (Exception e) {
            log.warn("WhatsApp send failed: {}", e.getMessage());
            return Status.FAILED;
        }
    }
}
