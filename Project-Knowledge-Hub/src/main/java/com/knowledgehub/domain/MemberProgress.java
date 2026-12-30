package com.knowledgehub.domain;

import java.util.UUID;

/**
 * Summary of a project member's onboarding checklist completion progress.
 */
public record MemberProgress(
        UUID userId,
        String name,
        String email,
        Role role,
        int completedCount,
        int totalCount,
        int completionPercentage
) {
}
