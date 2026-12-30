package com.knowledgehub.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * Represents a project workspace that isolates knowledge resources and members.
 */
public record Project(
        UUID id,
        String name,
        String description,
        int reviewIntervalDays,
        Instant createdAt
) {
}
