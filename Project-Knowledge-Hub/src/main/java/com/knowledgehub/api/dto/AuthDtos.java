package com.knowledgehub.api.dto;

import com.knowledgehub.domain.Role;
import jakarta.validation.constraints.NotBlank;

import java.util.List;
import java.util.UUID;

/**
 * Request and response DTOs for authentication and user profile endpoints.
 */
public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank String email,
            @NotBlank String password
    ) {
    }

    public record LoginResponse(
            String token,
            UUID userId,
            String name,
            String email,
            boolean mustChangePassword
    ) {
    }

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank String newPassword
    ) {
    }

    public record UpdateProfileRequest(
            @NotBlank String name
    ) {
    }

    public record UserProjectSummary(
            UUID projectId,
            String projectName,
            Role role
    ) {
    }

    public record UserProfileResponse(
            UUID userId,
            String name,
            String email,
            boolean mustChangePassword,
            List<UserProjectSummary> projects
    ) {
    }

    public record MessageResponse(String message) {
    }

    public record UserSummary(
            UUID userId,
            String name,
            String email
    ) {
    }
}
