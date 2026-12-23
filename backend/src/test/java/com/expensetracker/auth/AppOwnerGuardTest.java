package com.expensetracker.auth;

import com.expensetracker.common.ApiException;
import com.expensetracker.user.User;
import com.expensetracker.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AppOwnerGuardTest {

    private AppOwnerGuard guardWithOwner(User owner) {
        UserRepository users = mock(UserRepository.class);
        when(users.findFirstByDemoFalseOrderByCreatedAtAscIdAsc()).thenReturn(Optional.ofNullable(owner));
        return new AppOwnerGuard(users);
    }

    @Test
    void earliestAccountIsTheOwnerAndOthersAreRefused() {
        User owner = new User("owner@example.in", "hash", "Owner", false);
        User other = new User("other@example.in", "hash", "Other", false);
        AppOwnerGuard guard = guardWithOwner(owner);

        assertTrue(guard.isAppOwner(owner.getId()));
        guard.requireAppOwner(owner.getId()); // must not throw

        assertFalse(guard.isAppOwner(other.getId()));
        ApiException e = assertThrows(ApiException.class, () -> guard.requireAppOwner(other.getId()));
        assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
    }

    @Test
    void nobodyIsOwnerWhenThereAreNoRealAccounts() {
        AppOwnerGuard guard = guardWithOwner(null);
        assertFalse(guard.isAppOwner(UUID.randomUUID()));
        assertThrows(ApiException.class, () -> guard.requireAppOwner(UUID.randomUUID()));
    }
}
