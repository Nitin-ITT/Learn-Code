package com.knowledgehub.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * Represents an application user account.
 */
public record User(
        UUID id,
        String name,
        String email,
        String passwordHash,
        boolean mustChangePassword,
        UUID createdBy,
        Instant createdAt
) {
}
