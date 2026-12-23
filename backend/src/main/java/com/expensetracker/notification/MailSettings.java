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
                originOf(appUrl),
                trimToEmpty(host),
                trimToEmpty(brevoKey),
                brevoUrl);
    }

    /**
     * PUBLIC_URL is the site origin, but it is easy to paste a page URL such as
     * {@code https://arth.example/login}. Keeping that path would produce broken
     * reset links ({@code /login/reset-password}), so keep only scheme, host and port.
     * Unparseable values pass through trimmed so {@link #missingConfig} can flag them.
     */
    private static String originOf(String appUrl) {
        String trimmed = trimToEmpty(appUrl).replaceAll("/+$", "");
        try {
            URI uri = URI.create(trimmed);
            if (uri.getScheme() == null || uri.getHost() == null) return trimmed;
            String origin = uri.getScheme() + "://" + uri.getHost();
            return uri.getPort() >= 0 ? origin + ":" + uri.getPort() : origin;
        } catch (IllegalArgumentException e) {
            return trimmed;
        }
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
