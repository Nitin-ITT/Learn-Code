package com.knowledgehub.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Represents a knowledge resource (document or KT video link) in a project.
 */
public record Resource(
        UUID id,
        UUID projectId,
        UUID categoryId,
        UUID ownerId,
        String title,
        String description,
        ResourceType type,
        String link,
        LocalDate lastReviewed,
        Instant createdAt,
        Instant updatedAt
) {
}
