package com.knowledgehub.domain;

import java.util.UUID;

/**
 * Checklist item combined with the current user's completion status.
 */
public record ChecklistItemStatus(
        UUID id,
        UUID projectId,
        int position,
        String title,
        UUID resourceId,
        boolean completed
) {
}
