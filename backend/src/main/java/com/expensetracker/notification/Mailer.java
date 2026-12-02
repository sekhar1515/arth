package com.expensetracker.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Sends e-mail through Brevo's HTTPS API when BREVO_API_KEY is set (works on hosts that block mail ports, such as
 * Render's free plan), otherwise through SMTP when SPRING_MAIL_HOST is set. With neither, e-mail is unavailable.
 * MAIL_FROM is needed either way; with Brevo it must be a sender verified in your Brevo account.
 */
@Component
public class Mailer {
    private static final Logger log = LoggerFactory.getLogger(Mailer.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    private final ObjectProvider<JavaMailSender> sender;
    private final String from;
    private final String fromName;
    private final String appUrl;
    private final String host;
    private final String brevoKey;
    private final String brevoUrl;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public Mailer(ObjectProvider<JavaMailSender> sender, @Value("${app.mail.from:}") String from,
                  @Value("${app.mail.from-name:Arth}") String fromName,
                  @Value("${app.public-url:http://localhost:3000}") String appUrl,
                  @Value("${spring.mail.host:}") String host,
                  @Value("${app.mail.brevo-api-key:}") String brevoKey,
                  @Value("${app.mail.brevo-url:https://api.brevo.com/v3/smtp/email}") String brevoUrl) {
        this.sender = sender;
        this.host = host;
        this.from = from == null ? "" : from.trim();
        this.fromName = fromName == null || fromName.isBlank() ? "Arth" : fromName.trim();
        this.appUrl = appUrl;
        this.brevoKey = brevoKey == null ? "" : brevoKey.trim();
        this.brevoUrl = brevoUrl;
    }

    private boolean brevo() {
        return !brevoKey.isEmpty();
    }

    private boolean smtp() {
        return host != null && !host.isBlank() && sender.getIfAvailable() != null;
    }

    public boolean available() {
        return !from.isEmpty() && (brevo() || smtp());
    }

    /** Account e-mails (password reset): no notification footer, the link is used as given. */
    public boolean sendAccountEmail(String to, String subject, String body) {
        return deliver(to, "Arth: " + subject, body, "account e-mail");
    }

    public String appUrl() {
        return appUrl;
    }

    public boolean send(String to, String subject, String body, String link) {
        String text = body + (link != null ? "\n\nOpen in Arth: " + appUrl + link : "") + "\n\nYou can turn these e-mails off in Settings > Notifications.";
        return deliver(to, "Arth: " + subject, text, "e-mail notification");
    }

    private boolean deliver(String to, String subject, String text, String what) {
        if (!available()) return false;
        try {
            if (brevo()) return sendViaBrevo(to, subject, text, what);
            SimpleMailMessage m = new SimpleMailMessage();
            m.setFrom(from);
            m.setTo(to);
            m.setSubject(subject);
            m.setText(text);
            sender.getIfAvailable().send(m);
            return true;
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            log.warn("{} failed: {}", what, e.getMessage());
            return false;
        }
    }

    private boolean sendViaBrevo(String to, String subject, String text, String what) throws Exception {
        String payload = JSON.writeValueAsString(Map.of(
                "sender", Map.of("email", from, "name", fromName),
                "to", List.of(Map.of("email", to)),
                "subject", subject,
                "textContent", text));
        HttpRequest req = HttpRequest.newBuilder(URI.create(brevoUrl))
                .timeout(Duration.ofSeconds(20))
                .header("api-key", brevoKey)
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
