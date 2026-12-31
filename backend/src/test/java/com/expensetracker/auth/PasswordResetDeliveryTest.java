package com.expensetracker.auth;

import com.expensetracker.audit.AuditService;
import com.expensetracker.notification.Mailer;
import com.expensetracker.user.User;
import com.expensetracker.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Clock;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PasswordResetDeliveryTest {
    private final UserRepository users = mock(UserRepository.class);
    private final NamedParameterJdbcTemplate jdbc = mock(NamedParameterJdbcTemplate.class);
    private final Mailer mailer = mock(Mailer.class);
    private final LoginRateLimiter limiter = mock(LoginRateLimiter.class);
    private final PasswordResetService service = new PasswordResetService(users, jdbc, mock(PasswordEncoder.class), mailer,
            limiter, mock(SessionGuard.class), mock(AuditService.class), Clock.systemUTC());

    @BeforeEach void setUp() {
        when(limiter.tryAcquire(anyString(), anyInt(), any())).thenReturn(true);
        TransactionSynchronizationManager.initSynchronization();
    }
    @AfterEach void tearDown() { TransactionSynchronizationManager.clearSynchronization(); }

    @Test void sendsOnlyAfterTheTokenTransactionCommits() {
        var user = new User("user@example.com", "hash", "User", false);
        when(users.findByEmailIgnoreCase(user.getEmail())).thenReturn(Optional.of(user));
        when(mailer.available()).thenReturn(true);
        when(mailer.appUrl()).thenReturn("https://arth.example");
        when(mailer.sendAccountEmail(anyString(), anyString(), anyString())).thenReturn(true);

        service.request(user.getEmail(), "127.0.0.1");
        verify(mailer, never()).sendAccountEmail(anyString(), anyString(), anyString());
        var callbacks = TransactionSynchronizationManager.getSynchronizations();
        assertEquals(1, callbacks.size());
        callbacks.forEach(TransactionSynchronization::afterCommit);
        verify(mailer).sendAccountEmail(eq(user.getEmail()), eq("reset your password"), contains("https://arth.example/reset-password?token="));
    }

    @Test void disabledMailDoesNotInvalidateExistingResetLinks() {
        when(mailer.available()).thenReturn(false);
        service.request("user@example.com", "127.0.0.1");
        verifyNoInteractions(jdbc, users);
        assertTrue(TransactionSynchronizationManager.getSynchronizations().isEmpty());
    }
}
