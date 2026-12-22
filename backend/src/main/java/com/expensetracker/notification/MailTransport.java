package com.expensetracker.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Strategy for actually delivering one e-mail. {@link Mailer} picks the implementation once at start-up
 * from the configuration; adding a provider later means one new implementation, not edits to Mailer.
 */
interface MailTransport {
    boolean send(MailSettings settings, String to, String subject, String text, String what) throws Exception;
}

final class BrevoMailTransport implements MailTransport {
    private static final Logger log = LoggerFactory.getLogger(BrevoMailTransport.class);
    private static final ObjectMapper JSON = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    @Override
    public boolean send(MailSettings settings, String to, String subject, String text, String what) throws Exception {
        String payload = JSON.writeValueAsString(Map.of(
                "sender", Map.of("email", settings.from(), "name", settings.fromName()),
                "to", List.of(Map.of("email", to)),
                "subject", subject,
                "textContent", text));
        HttpRequest req = HttpRequest.newBuilder(URI.create(settings.brevoUrl()))
                .timeout(Duration.ofSeconds(20))
                .header("api-key", settings.brevoKey())
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() / 100 == 2) return true;
        // e.g. 401 wrong key, 400 sender not verified in Brevo; never log the key
        String body = res.body() == null ? "" : res.body();
        log.warn("{} failed: Brevo answered {} {}", what, res.statusCode(), body.length() > 300 ? body.substring(0, 300) : body);
        return false;
    }
}

final class SmtpMailTransport implements MailTransport {
    private final ObjectProvider<JavaMailSender> sender;

    SmtpMailTransport(ObjectProvider<JavaMailSender> sender) {
        this.sender = sender;
    }

    @Override
    public boolean send(MailSettings settings, String to, String subject, String text, String what) {
        SimpleMailMessage m = new SimpleMailMessage();
        m.setFrom(settings.from());
        m.setTo(to);
        m.setSubject(subject);
        m.setText(text);
        sender.getIfAvailable().send(m);
        return true;
    }
}
