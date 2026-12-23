package com.expensetracker.auth;

import com.expensetracker.common.ApiException;
import com.expensetracker.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Guards actions that change shared, server-wide data (today: uploading an exchange bhavcopy, which re-prices
 * every user's holdings). There is no admin role, so the app owner is the earliest-created non-demo account —
 * on a personal/family server that is whoever set Arth up and registered first.
 */
@Component
public class AppOwnerGuard {

    private final UserRepository users;

    public AppOwnerGuard(UserRepository users) {
        this.users = users;
    }

    public boolean isAppOwner(UUID userId) {
        return userId != null && users.findFirstByDemoFalseOrderByCreatedAtAscIdAsc()
                .map(owner -> owner.getId().equals(userId))
                .orElse(false);
    }

    /** Throws 403 unless {@code userId} is the app owner. */
    public void requireAppOwner(UUID userId) {
        if (!isAppOwner(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "Only the app owner (the first account created on this server) can do this, because it changes data for everyone.");
        }
    }
}
