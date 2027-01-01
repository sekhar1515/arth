package com.expensetracker.it;

import com.expensetracker.notification.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class HoldingAlertDeduplicationIT extends IntegrationTestBase {
    @Autowired NotificationService notifications;

    @Test void deletingInboxEntryDoesNotResendSameHoldingAlert() throws Exception {
        UUID user = register().userId();
        String key = "holding-fall:SELF:" + UUID.randomUUID() + ":2026-12-23";
        assertTrue(notifications.notify(user, NotificationService.Topic.INVESTMENT, "HOLDING_FALL", "WARNING",
                "A holding fell", "Example", "/investments", key));
        var entries = notifications.list(user, false, 20);
        assertEquals(1, entries.size());
        notifications.delete(user, entries.getFirst().id());
        assertFalse(notifications.notify(user, NotificationService.Topic.INVESTMENT, "HOLDING_FALL", "WARNING",
                "A holding fell", "Example", "/investments", key));
        assertTrue(notifications.list(user, false, 20).isEmpty());
        assertTrue(notifications.notify(user, NotificationService.Topic.INVESTMENT, "HOLDING_FALL", "WARNING",
                "A holding fell", "Example", "/investments", key + ":next"));
    }
}
