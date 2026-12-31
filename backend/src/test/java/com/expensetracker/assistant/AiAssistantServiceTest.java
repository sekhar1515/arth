package com.expensetracker.assistant;

import com.expensetracker.auth.LoginRateLimiter;
import com.expensetracker.common.ApiException;
import com.expensetracker.user.UserPreferences;
import com.expensetracker.user.UserPreferencesRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import java.util.List;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import static org.mockito.ArgumentMatchers.*;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AiAssistantServiceTest {
    private final AssistantService local = mock(AssistantService.class);
    private final UserPreferencesRepository prefs = mock(UserPreferencesRepository.class);
    private final LoginRateLimiter limiter = mock(LoginRateLimiter.class);
    private final UUID user = UUID.randomUUID();
    private AiAssistantService service(String key) {
        return new AiAssistantService(local, prefs, limiter, new ObjectMapper(), key, "configured-model");
    }
    @Test void disabledWhenKeyIsMissing() {
        var service = service("");
        assertFalse(service.configured());
        assertEquals("AI_UNAVAILABLE", assertThrows(ApiException.class, () -> service.explain(user, "hello", true)).getCode());
        verifyNoInteractions(local, prefs);
    }
    @Test void requiresExplicitSessionConfirmation() {
        assertEquals("AI_CONSENT_REQUIRED", assertThrows(ApiException.class, () -> service("key").explain(user, "hello", false)).getCode());
        verifyNoInteractions(local, prefs);
    }
    @Test void requiresSavedConsentForThisUser() {
        when(prefs.findById(user)).thenReturn(Optional.of(new UserPreferences(user)));
        assertEquals("AI_CONSENT_REQUIRED", assertThrows(ApiException.class, () -> service("key").explain(user, "hello", true)).getCode());
        verifyNoInteractions(local);
    }
    @Test void sendsOnlyAfterConsentAndReadsMessageFromResponse() throws Exception {
        var preference = new UserPreferences(user);
        preference.setExternalAiConsent(true);
        when(prefs.findById(user)).thenReturn(Optional.of(preference));
        when(limiter.tryAcquire(anyString(), anyInt(), any())).thenReturn(true);
        var localAnswer = new AssistantService.Answer("question", IntentParser.Type.HELP, "", "local answer", List.of(), List.of(), List.of(), List.of(), "local");
        when(local.ask(user, "question")).thenReturn(localAnswer);
        HttpClient client = mock(HttpClient.class);
        @SuppressWarnings("unchecked") HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("{\"status\":\"completed\",\"output\":[{\"type\":\"reasoning\"},{\"type\":\"message\",\"content\":[{\"type\":\"output_text\",\"text\":\"explanation\"}]}]}");
        when(client.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);
        var ai = new AiAssistantService(local, prefs, limiter, new ObjectMapper(), "key", "model", client);
        var result = ai.explain(user, "question", true);
        assertEquals("explanation", result.explanation());
        assertEquals(localAnswer, result.local());
        verify(client).send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class));
    }
}
