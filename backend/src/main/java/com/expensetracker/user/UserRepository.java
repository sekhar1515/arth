package com.expensetracker.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    /** The app owner: the earliest-created real (non-demo) account. Id breaks created-at ties deterministically. */
    Optional<User> findFirstByDemoFalseOrderByCreatedAtAscIdAsc();
}
