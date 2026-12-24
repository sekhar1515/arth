package com.expensetracker.transaction;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Derives the UPI/payment app from free text (bank description, notes,
 * counterparty) when the user never explicitly picked one — e.g.
 * "UPI via super.money", "Paid using PhonePe", "GPay payment".
 * Explicitly stored provider always wins; this only fills the gap so the
 * dashboard app breakdown and app filter don't silently lose those rows.
 */
public final class PaymentAppDeriver {

    private record App(String name, List<String> needles) {
    }

    private static final List<App> APPS = List.of(
            new App("super.money", List.of("super.money", "super money", "supermoney", "@superyes")),
            new App("PhonePe", List.of("phonepe", "phone pe", "@ybl", "@ibl", "@axl")),
            new App("Google Pay", List.of("google pay", "gpay", "g-pay", "@okaxis", "@okhdfcbank", "@okicici", "@oksbi")),
            new App("Paytm", List.of("paytm", "@ptyes", "@ptaxis", "@pthdfc", "@ptsbi")),
            new App("Amazon Pay", List.of("amazon pay", "@apl", "@yapl", "@rapl")),
            new App("WhatsApp Pay", List.of("whatsapp pay", "@waicici", "@wahdfcbank")),
            new App("CRED", List.of("cred club", "via cred", "cred pay")),
            new App("BHIM", List.of("bhim")));

    private PaymentAppDeriver() {
    }

    public static Optional<String> derive(String... texts) {
        StringBuilder hay = new StringBuilder();
        for (String t : texts) {
            if (t != null) hay.append(' ').append(t.toLowerCase(Locale.ROOT));
        }
        String text = hay.toString();
        if (text.isBlank()) return Optional.empty();
        for (App app : APPS) {
            for (String needle : app.needles()) {
                if (text.contains(needle)) return Optional.of(app.name());
            }
        }
        return Optional.empty();
    }

    /** Stored provider if present, else derived from text, else null. */
    public static String effectiveProvider(String stored, String... texts) {
        if (stored != null && !stored.isBlank()) return stored;
        return derive(texts).orElse(null);
    }
}
