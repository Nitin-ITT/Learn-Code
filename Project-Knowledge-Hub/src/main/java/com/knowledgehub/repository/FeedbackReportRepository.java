package com.knowledgehub.repository;

import com.knowledgehub.domain.FeedbackReport;
import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.PageResult;
import com.knowledgehub.domain.ReportStatus;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence operations for {@link FeedbackReport} records.
 */
public interface FeedbackReportRepository {

    FeedbackReport save(FeedbackReport report);

    Optional<FeedbackReport> findById(UUID projectId, UUID reportId);

    PageResult<FeedbackReport> findByProjectAndStatus(
            UUID projectId,
            ReportStatus status,
            UUID resourceOwnerIdOrNull,
            PageRequest pageRequest
    );

    void resolve(UUID projectId, UUID reportId, UUID resolvedBy, Instant resolvedAt);
}
