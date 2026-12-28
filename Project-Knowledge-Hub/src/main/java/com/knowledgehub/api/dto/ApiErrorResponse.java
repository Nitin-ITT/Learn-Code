package com.knowledgehub.api.dto;

import java.time.Instant;

/**
 * Standard JSON error payload returned by all REST API endpoints.
 */
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path
) {
}
