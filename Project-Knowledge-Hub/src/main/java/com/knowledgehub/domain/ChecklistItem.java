package com.knowledgehub.domain;

import java.util.UUID;

/**
 * Ordered onboarding checklist task within a project.
 */
public record ChecklistItem(
        UUID id,
        UUID projectId,
        int position,
        String title,
        UUID resourceId
) {
}
