package com.knowledgehub.domain;

import java.util.List;

/**
 * Paginated query result returned by repositories and services.
 *
 * @param <T> element type
 */
public record PageResult<T>(
        List<T> items,
        int page,
        int size,
        long totalElements
) {
    public int totalPages() {
        if (size <= 0) {
            return 0;
        }
        return (int) Math.ceil((double) totalElements / size);
    }

    public boolean hasNext() {
        return page + 1 < totalPages();
    }

    public boolean hasPrevious() {
        return page > 0;
    }
}
