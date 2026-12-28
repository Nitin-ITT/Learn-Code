package com.knowledgehub.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * Tracks completion of a checklist item by a user.
 */
public record UserProgress(
        UUID userId,
        UUID itemId,
        Instant completedAt
) {
}
