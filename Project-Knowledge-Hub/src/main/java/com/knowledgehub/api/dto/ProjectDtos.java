package com.knowledgehub.api.dto;

import com.knowledgehub.domain.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

/**
 * Request and response DTOs for project and membership endpoints.
 */
public final class ProjectDtos {

    private ProjectDtos() {
    }

    public record CreateProjectRequest(
            @NotBlank String name,
            String description,
            Integer reviewIntervalDays
    ) {
    }

    public record UpdateProjectRequest(
            @NotBlank String name,
            String description,
            Integer reviewIntervalDays
    ) {
    }

    public record AddMemberRequest(
            String name,
            @NotBlank String email,
            @NotNull Role role,
            String initialPassword
    ) {
    }

    public record AddMemberResponse(
            String message,
            UUID userId,
            Role role,
            boolean mustChangePassword
    ) {
    }

    public record ChangeRoleRequest(
            @NotNull Role role
    ) {
    }

    public record MemberResponse(
            UUID userId,
            String name,
            String email,
            Role role,
            Instant addedAt
    ) {
    }
}
