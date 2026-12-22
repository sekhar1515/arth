package com.expensetracker.notification;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class MailerTest {

    private HttpServer server;
    private final AtomicReference<String> body = new AtomicReference<>();
    private final AtomicReference<String> key = new AtomicReference<>();

    @AfterEach
    void stop() {
        if (server != null) server.stop(0);
    }

    @SuppressWarnings("unchecked")
    private Mailer mailer(String from, String brevoKey, int status) throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v3/smtp/email", ex -> {
            body.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            key.set(ex.getRequestHeaders().getFirst("api-key"));
            byte[] out = "{\"messageId\":\"x\"}".getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(status, out.length);
            ex.getResponseBody().write(out);
            ex.close();
        });
        server.start();
        ObjectProvider<JavaMailSender> none = mock(ObjectProvider.class);
        return new Mailer(none, from, "Arth", "https://arth.example", "", brevoKey,
                "http://127.0.0.1:" + server.getAddress().getPort() + "/v3/smtp/email");
    }

    @Test
    void sendsThroughBrevoWhenAKeyIsSet() throws Exception {
        Mailer m = mailer("me@gmail.com", "xkeysib-test", 201);
        assertTrue(m.available());
        assertTrue(m.sendAccountEmail("user@example.com", "reset your password", "Open this link: https://arth.example/reset"));
        assertEquals("xkeysib-test", key.get());
        JsonNode j = new ObjectMapper().readTree(body.get());
        assertEquals("me@gmail.com", j.get("sender").get("email").asText());
        assertEquals("user@example.com", j.get("to").get(0).get("email").asText());
        assertEquals("Arth: reset your password", j.get("subject").asText());
        assertTrue(j.get("textContent").asText().contains("https://arth.example/reset"));
    }

    @Test
    void reportsFailureWhenBrevoRefuses() throws Exception {
        Mailer m = mailer("unverified@gmail.com", "xkeysib-test", 400);
        assertFalse(m.sendAccountEmail("user@example.com", "reset", "x"));
    }

    @Test
    void unavailableWithoutAFromAddressOrAKey() throws Exception {
        assertFalse(mailer("", "xkeysib-test", 201).available());
        stop();
        assertFalse(mailer("me@gmail.com", "", 201).available());
    }

    @Test
    void unavailableWithoutAUsablePublicUrlOrSender() {
        ObjectProvider<JavaMailSender> none = mock(ObjectProvider.class);
        // A blank PUBLIC_URL (easy to leave blank on Render) would make reset links relative and useless.
        Mailer blankUrl = new Mailer(none, "me@gmail.com", "Arth", "", "", "xkeysib-test", "https://api.brevo.com/v3/smtp/email");
        assertFalse(blankUrl.available());
        assertTrue(blankUrl.missingConfig().stream().anyMatch(m -> m.startsWith("PUBLIC_URL")));
        Mailer badSender = new Mailer(none, "not-an-address", "Arth", "https://arth.example/", "", "xkeysib-test", "https://api.brevo.com/v3/smtp/email");
        assertFalse(badSender.available());
        assertEquals("https://arth.example", badSender.appUrl()); // trailing slash normalised for link building
    }
}
