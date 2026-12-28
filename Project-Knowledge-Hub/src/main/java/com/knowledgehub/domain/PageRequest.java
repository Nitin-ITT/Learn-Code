package com.knowledgehub.domain;

/**
 * Pagination parameters (0-based page index).
 */
public record PageRequest(int page, int size) {

    public PageRequest {
        if (page < 0) {
            throw new IllegalArgumentException("Page index must be >= 0");
        }
        if (size <= 0 || size > 100) {
            throw new IllegalArgumentException("Page size must be between 1 and 100");
        }
    }

    public int offset() {
        return page * size;
    }
}
