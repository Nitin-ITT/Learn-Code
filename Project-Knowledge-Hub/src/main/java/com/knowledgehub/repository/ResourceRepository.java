package com.knowledgehub.repository;

import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.PageResult;
import com.knowledgehub.domain.Resource;
import com.knowledgehub.domain.ResourceType;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence operations for project-scoped {@link Resource} records.
 */
public interface ResourceRepository {

    Resource save(Resource resource);

    Optional<Resource> findById(UUID projectId, UUID resourceId);

    PageResult<Resource> search(
            UUID projectId,
            String keyword,
            UUID categoryId,
            ResourceType type,
            PageRequest pageRequest
    );

    PageResult<Resource> findByOwner(UUID projectId, UUID ownerId, PageRequest pageRequest);

    PageResult<Resource> findDueForReview(
            UUID projectId,
            LocalDate cutoffDate,
            UUID ownerIdOrNull,
            PageRequest pageRequest
    );

    PageResult<Resource> findWithoutOwner(UUID projectId, PageRequest pageRequest);

    void update(Resource resource);

    void updateOwner(UUID projectId, UUID resourceId, UUID newOwnerId);

    void updateLastReviewed(UUID projectId, UUID resourceId, LocalDate reviewedDate);

    void reassignCategory(UUID projectId, UUID sourceCategoryId, UUID targetCategoryId);

    long countByCategory(UUID projectId, UUID categoryId);

    void deleteById(UUID projectId, UUID resourceId);
}
