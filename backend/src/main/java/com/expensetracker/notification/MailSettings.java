package com.expensetracker.notification;

import org.springframework.util.StringUtils;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * Immutable, normalised e-mail configuration. All blank/null handling and validation lives here, once,
 * so the rest of the mail code never repeats {@code value == null ? "" : value.trim()}.
 */
record MailSettings(String from, String fromName, String appUrl, String host, String brevoKey, String brevoUrl) {

    enum Provider { BREVO, SMTP, NONE }

    static MailSettings of(String from, String fromName, String appUrl, String host, String brevoKey, String brevoUrl) {
        return new MailSettings(
                trimToEmpty(from),
                defaultIfBlank(fromName, "Arth"),
                trimToEmpty(appUrl).replaceAll("/+$", ""),
                trimToEmpty(host),
                trimToEmpty(brevoKey),
                brevoUrl);
    }

    private static String trimToEmpty(String value) {
        return StringUtils.hasText(value) ? value.trim() : "";
    }

    private static String defaultIfBlank(String value, String fallback) {
        return StringUtils.hasText(value) ? value.trim() : fallback;
    }

    boolean hasBrevoKey() {
        return StringUtils.hasText(brevoKey);
    }

    boolean hasSmtpHost() {
        return StringUtils.hasText(host);
    }

    /** Brevo wins when both are configured: its HTTPS API works on hosts that block mail ports. */
    Provider provider(boolean smtpSenderAvailable) {
        if (hasBrevoKey()) return Provider.BREVO;
        if (hasSmtpHost() && smtpSenderAvailable) return Provider.SMTP;
        return Provider.NONE;
    }

    private boolean validFrom() {
        int at = from.indexOf('@');
        return at > 0 && at == from.lastIndexOf('@') && at < from.length() - 1 && !from.contains(" ");
    }

    private boolean validAppUrl() {
        try {
            URI uri = URI.create(appUrl);
            return ("http".equals(uri.getScheme()) || "https".equals(uri.getScheme())) && uri.getHost() != null;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** Names of the settings still needed before e-mail can be sent (never their values). */
    List<String> missingConfig(boolean smtpSenderAvailable) {
        List<String> missing = new ArrayList<>();
        if (provider(smtpSenderAvailable) == Provider.NONE) missing.add("BREVO_API_KEY or SPRING_MAIL_HOST");
        if (!validFrom()) missing.add("MAIL_FROM (a verified sender address)");
        if (!validAppUrl()) missing.add("PUBLIC_URL (the deployed web address, e.g. https://arth.example.com)");
        return missing;
    }
}
