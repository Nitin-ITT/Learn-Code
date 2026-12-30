package com.knowledgehub.domain;

import java.util.UUID;

/**
 * Knowledge category scoped to a single project.
 */
public record Category(
        UUID id,
        UUID projectId,
        String name
) {
}
