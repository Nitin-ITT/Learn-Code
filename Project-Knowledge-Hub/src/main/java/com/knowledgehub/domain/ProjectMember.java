package com.knowledgehub.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * Membership linking a user to a project with a specific role.
 */
public record ProjectMember(
        UUID projectId,
        UUID userId,
        Role role,
        UUID addedBy,
        Instant createdAt
) {
}
