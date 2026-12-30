package com.knowledgehub.domain;

import java.util.UUID;

/**
 * Explicit caller identity passed to service methods (from console session in Phase 1, JWT in Phase 2).
 */
public record UserContext(
        UUID userId,
        String name,
        String email,
        boolean mustChangePassword
) {
}
