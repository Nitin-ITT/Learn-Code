package com.knowledgehub.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * Feedback report submitted by a project member for outdated or missing knowledge.
 */
public record FeedbackReport(
        UUID id,
        UUID projectId,
        UUID resourceId,
        UUID reportedBy,
        ReportType type,
        String message,
        ReportStatus status,
        Instant createdAt,
        Instant resolvedAt,
        UUID resolvedBy
) {
}
