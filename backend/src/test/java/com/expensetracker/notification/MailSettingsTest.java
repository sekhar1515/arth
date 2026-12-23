package com.expensetracker.notification;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MailSettingsTest {

    @Test
    void normalisesBlanksAndWhitespaceOnce() {
        MailSettings s = MailSettings.of("  me@gmail.com ", " ", " https://arth.example/// ", null, " key ", "url");
        assertEquals("me@gmail.com", s.from());
        assertEquals("Arth", s.fromName());
        assertEquals("https://arth.example", s.appUrl());
        assertEquals("", s.host());
        assertEquals("key", s.brevoKey());
        assertTrue(s.missingConfig(false).isEmpty());
    }

    @Test
    void stripsPagePathFromPublicUrlSoResetLinksStayValid() {
        MailSettings s = MailSettings.of("me@gmail.com", "Arth",
                "https://arth-sekhar.vercel.app/login", null, "key", "url");
        assertEquals("https://arth-sekhar.vercel.app", s.appUrl());
        assertTrue(s.missingConfig(false).isEmpty());
    }

    @Test
    void brevoWinsOverSmtpAndMissingSettingsAreNamed() {
        MailSettings both = MailSettings.of("me@gmail.com", "Arth", "https://arth.example", "smtp.example", "key", "url");
        assertEquals(MailSettings.Provider.BREVO, both.provider(true));

        MailSettings none = MailSettings.of("", "Arth", "", "", "", "url");
        assertEquals(MailSettings.Provider.NONE, none.provider(false));
        assertEquals(3, none.missingConfig(false).size());
    }
}
