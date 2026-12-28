package com.knowledgehub.api.dto;

import com.knowledgehub.domain.ReportStatus;
import com.knowledgehub.domain.ReportType;
import com.knowledgehub.domain.ResourceType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Request and response DTOs for categories, resources, onboarding checklists, and feedback reports.
 */
public final class KnowledgeDtos {

    private KnowledgeDtos() {
    }

    public record CategoryRequest(
            @NotBlank String name
    ) {
    }

    public record MergeCategoryRequest(
            @NotNull UUID targetCategoryId
    ) {
    }

    public record ResourceRequest(
            @NotNull UUID categoryId,
            @NotBlank String title,
            String description,
            @NotNull ResourceType type,
            @NotBlank String link
    ) {
    }

    public record AssignOwnerRequest(
            @NotNull UUID ownerId
    ) {
    }

    public record ChecklistItemRequest(
            @Min(1) int position,
            @NotBlank String title,
            UUID resourceId
    ) {
    }

    public record SubmitReportRequest(
            UUID resourceId,
            @NotNull ReportType type,
            @NotBlank String message
    ) {
    }

    public record FeedbackReportResponse(
            UUID id,
            UUID projectId,
            UUID resourceId,
            String resourceTitle,
            UUID reportedBy,
            String reportedByName,
            String reportedByEmail,
            ReportType type,
            String message,
            ReportStatus status,
            Instant createdAt,
            Instant resolvedAt,
            UUID resolvedBy,
            String resolvedByName
    ) {
    }

    public record ResourceResponse(
            UUID id,
            UUID projectId,
            UUID categoryId,
            String categoryName,
            UUID ownerId,
            String ownerName,
            String ownerEmail,
            String title,
            String description,
            ResourceType type,
            String link,
            LocalDate lastReviewed,
            LocalDate nextReviewDate,
            boolean dueForReview,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record ChecklistItemResponse(
            UUID id,
            UUID projectId,
            int position,
            String title,
            UUID resourceId,
            String resourceTitle,
            String resourceLink,
            boolean completed
    ) {
    }
}
