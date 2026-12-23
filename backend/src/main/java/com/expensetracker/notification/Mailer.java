package com.expensetracker.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Sends e-mail through Brevo's HTTPS API when BREVO_API_KEY is set (works on hosts that block mail ports, such as
 * Render's free plan), otherwise through SMTP when SPRING_MAIL_HOST is set. With neither, e-mail is unavailable.
 * MAIL_FROM is needed either way; with Brevo it must be a sender verified in your Brevo account.
 *
 * <p>Configuration normalisation/validation lives in {@link MailSettings}; delivery lives behind the
 * {@link MailTransport} strategy chosen once here. This class only orchestrates.
 */
@Component
public class Mailer {
    private static final Logger log = LoggerFactory.getLogger(Mailer.class);

    private final MailSettings settings;
    private final MailSettings.Provider provider;
    private final MailTransport transport; // null when no provider is configured

    public Mailer(ObjectProvider<JavaMailSender> sender, @Value("${app.mail.from:}") String from,
                  @Value("${app.mail.from-name:Arth}") String fromName,
                  @Value("${app.public-url:http://localhost:3000}") String appUrl,
                  @Value("${spring.mail.host:}") String host,
                  @Value("${app.mail.brevo-api-key:}") String brevoKey,
                  @Value("${app.mail.brevo-url:https://api.brevo.com/v3/smtp/email}") String brevoUrl) {
        this.settings = MailSettings.of(from, fromName, appUrl, host, brevoKey, brevoUrl);
        this.provider = settings.provider(sender.getIfAvailable() != null);
        this.transport = switch (provider) {
            case BREVO -> new BrevoMailTransport();
            case SMTP -> new SmtpMailTransport(sender);
            case NONE -> null;
        };
        // Say at start-up whether forgot-password e-mail can work, without ever logging a key or password.
        if (available()) {
            log.info("E-mail enabled via {} from {}; links point to {}", providerName(), settings.from(), settings.appUrl());
        } else {
            log.warn("E-mail disabled (missing {}); password reset e-mail won't work until it's configured "
                    + "(reset links are never written to this log). "
                    + "Set BREVO_API_KEY (recommended on Render) or SPRING_MAIL_HOST, plus MAIL_FROM and PUBLIC_URL.", String.join(", ", missingConfig()));
        }
    }

    /** Names of the settings still needed before e-mail can be sent (never their values). */
    public List<String> missingConfig() {
        return settings.missingConfig(provider == MailSettings.Provider.SMTP);
    }

    public String providerName() {
        return switch (provider) {
            case BREVO -> "Brevo";
            case SMTP -> "SMTP";
            case NONE -> "none";
        };
    }

    public boolean available() {
        return transport != null && missingConfig().isEmpty();
    }

    /** Account e-mails (password reset): no notification footer, the link is used as given. */
    public boolean sendAccountEmail(String to, String subject, String body) {
        return deliver(to, "Arth: " + subject, body, "account e-mail");
    }

    public String appUrl() {
        return settings.appUrl();
    }

    public boolean send(String to, String subject, String body, String link) {
        String text = body + (link != null ? "\n\nOpen in Arth: " + settings.appUrl() + link : "") + "\n\nYou can turn these e-mails off in Settings > Notifications.";
        return deliver(to, "Arth: " + subject, text, "e-mail notification");
    }

    private boolean deliver(String to, String subject, String text, String what) {
        if (!available()) return false;
        try {
            return transport.send(settings, to, subject, text, what);
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            log.warn("{} failed: {}", what, e.getMessage());
            return false;
        }
    }
}
