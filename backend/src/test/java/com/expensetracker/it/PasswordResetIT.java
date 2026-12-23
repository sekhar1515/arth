package com.expensetracker.it;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Password reset over a fake SMTP sender: the reset link must arrive by e-mail only and never appear in the
 * server log, so these tests capture the outgoing message instead of reading the log for a token.
 */
@ExtendWith(OutputCaptureExtension.class)
@TestPropertySource(properties = {
        "spring.mail.host=localhost",
        "app.mail.from=arth@example.in",
        "app.public-url=https://arth.example"
})
class PasswordResetIT extends IntegrationTestBase {

    private static final List<SimpleMailMessage> SENT = new CopyOnWriteArrayList<>();

    @TestConfiguration
    static class FakeMail {
        @Bean
        @Primary
        JavaMailSender fakeJavaMailSender() {
            JavaMailSender sender = mock(JavaMailSender.class);
            doAnswer(invocation -> {
                SENT.add(invocation.getArgument(0));
                return null;
            }).when(sender).send(any(SimpleMailMessage.class));
            return sender;
        }
    }

    private String emailOf(Session s) throws Exception {
        return getJson(s, "/api/auth/me").get("email").asText();
    }

    /** The token from the most recent reset e-mail sent to {@code email}. */
    private String linkToken(String email) {
        String token = null;
        for (SimpleMailMessage message : SENT) {
            if (message.getTo() == null || !Arrays.asList(message.getTo()).contains(email)) continue;
            Matcher m = Pattern.compile("reset-password\\?token=([A-Za-z0-9_-]+)").matcher(message.getText() == null ? "" : message.getText());
            if (m.find()) token = m.group(1);
        }
        assertNotNull(token, "reset link e-mailed to " + email);
        return token;
    }

    @Test
    void forgotPasswordResetsAndSignsOutEverySession(CapturedOutput out) throws Exception {
        Session s = register();
        String email = emailOf(s);
        // unknown e-mails get the same answer, so the endpoint doesn't reveal who has an account
        postJson(null, "/api/auth/forgot-password", Map.of("email", "nobody-" + email), 202);
        postJson(null, "/api/auth/forgot-password", Map.of("email", email.toUpperCase()), 202);
        String token = linkToken(email);
        // the live link must never be written to the server log
        assertFalse(out.getAll().contains(token), "reset token must not be logged");
        assertFalse(out.getAll().contains("reset-password?token="), "reset link must not be logged");

        postJson(null, "/api/auth/reset-password", Map.of("token", token, "newPassword", "short"), 400);
        postJson(null, "/api/auth/reset-password", Map.of("token", "made-up-token", "newPassword", "brand-new-pass-77"), 400);
        postJson(null, "/api/auth/reset-password", Map.of("token", token, "newPassword", "brand-new-pass-77"), 204);

        call(s, get("/api/auth/me"), 401); // the session from before the reset no longer works
        postJson(null, "/api/auth/reset-password", Map.of("token", token, "newPassword", "another-pass-88"), 400); // single use

        postJson(null, "/api/auth/login", Map.of("email", email, "password", "correct-horse-42"), 401);
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "password", "brand-new-pass-77")))).andReturn();
        assertEquals(200, r.getResponse().getStatus());
        Cookie fresh = r.getResponse().getCookie("arth_session");
        assertEquals(200, mvc.perform(get("/api/auth/me").cookie(fresh)).andReturn().getResponse().getStatus());
    }

    @Test
    void aNewLinkReplacesTheOldOne() throws Exception {
        Session s = register();
        String email = emailOf(s);
        postJson(null, "/api/auth/forgot-password", Map.of("email", email), 202);
        String first = linkToken(email);
        postJson(null, "/api/auth/forgot-password", Map.of("email", email), 202);
        String second = linkToken(email);
        assertNotEquals(first, second);
        postJson(null, "/api/auth/reset-password", Map.of("token", first, "newPassword", "brand-new-pass-77"), 400);
        postJson(null, "/api/auth/reset-password", Map.of("token", second, "newPassword", "brand-new-pass-77"), 204);
    }

    @Test
    void changingPasswordKeepsThisDeviceSignedInButEndsOthers() throws Exception {
        Session s = register();
        MvcResult r = mvc.perform(post("/api/auth/password").cookie(s.cookie()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("currentPassword", "correct-horse-42", "newPassword", "brand-new-pass-77")))).andReturn();
        assertEquals(200, r.getResponse().getStatus());
        Cookie renewed = r.getResponse().getCookie("arth_session");
        assertNotNull(renewed);
        call(s, get("/api/auth/me"), 401);
        assertEquals(200, mvc.perform(get("/api/auth/me").cookie(renewed)).andReturn().getResponse().getStatus());
    }

    @Test
    void registrationInfoSaysWhetherEmailWorks() throws Exception {
        JsonNode info = getJson(null, "/api/auth/registration-info");
        assertTrue(info.get("emailAvailable").asBoolean(), "fake SMTP sender is configured for this test class");
    }
}
