package com.jmit.preplacement;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jmit.preplacement.config.AppProperties;
import com.jmit.preplacement.service.CloudApiWhatsAppSender;
import com.jmit.preplacement.service.WhatsAppSender.Status;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

/** Checks the request we send to Meta's WhatsApp Cloud API against a local stand-in server. */
class CloudApiWhatsAppSenderTest {

    @Test
    void sendsTemplateMessageWithBearerToken() throws Exception {
        AtomicReference<String> path = new AtomicReference<>(), auth = new AtomicReference<>(), body = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        int[] status = {200};
        server.createContext("/", ex -> {
            path.set(ex.getRequestURI().getPath());
            auth.set(ex.getRequestHeaders().getFirst("Authorization"));
            body.set(new String(ex.getRequestBody().readAllBytes()));
            ex.sendResponseHeaders(status[0], -1);
            ex.close();
        });
        server.start();
        try {
            var cfg = new AppProperties.WhatsApp("TOKEN123", "555", "practice_reminder", "en",
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/v20.0");
            var sender = new CloudApiWhatsAppSender(cfg, new ObjectMapper());

            assertThat(sender.send("919876543210", "Asha")).isEqualTo(Status.SENT);
            assertThat(path.get()).isEqualTo("/v20.0/555/messages");
            assertThat(auth.get()).isEqualTo("Bearer TOKEN123");
            JsonNode j = new ObjectMapper().readTree(body.get());
            assertThat(j.get("messaging_product").asText()).isEqualTo("whatsapp");
            assertThat(j.get("to").asText()).isEqualTo("919876543210");
            assertThat(j.get("type").asText()).isEqualTo("template");
            assertThat(j.at("/template/name").asText()).isEqualTo("practice_reminder");
            assertThat(j.at("/template/components/0/parameters/0/text").asText()).isEqualTo("Asha");

            status[0] = 401;
            assertThat(sender.send("919876543210", "Asha")).isEqualTo(Status.FAILED);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void notConfiguredWithoutSettings() {
        assertThat(new AppProperties.WhatsApp("", "", "", "en", "x").configured()).isFalse();
        assertThat(new AppProperties.WhatsApp("t", "1", "tpl", "en", "x").configured()).isTrue();
    }
}
