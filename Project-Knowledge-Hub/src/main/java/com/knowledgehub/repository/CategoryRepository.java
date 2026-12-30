package com.knowledgehub.repository;

import com.knowledgehub.domain.Category;
import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.PageResult;

import java.util.Optional;
import java.util.UUID;

/**
 * Persistence operations for project-scoped {@link Category} records.
 */
public interface CategoryRepository {

    Category save(Category category);

    Optional<Category> findById(UUID projectId, UUID categoryId);

    Optional<Category> findByName(UUID projectId, String name);

    PageResult<Category> findByProjectId(UUID projectId, PageRequest pageRequest);

    void rename(UUID projectId, UUID categoryId, String newName);

    void deleteById(UUID projectId, UUID categoryId);
}
