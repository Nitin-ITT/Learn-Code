package com.knowledgehub.repository;

import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.PageResult;
import com.knowledgehub.domain.Project;

import java.util.Optional;
import java.util.UUID;

/**
 * Persistence operations for {@link Project} workspaces.
 */
public interface ProjectRepository {

    Project save(Project project);

    Optional<Project> findById(UUID id);

    PageResult<Project> findByMemberUserId(UUID userId, PageRequest pageRequest);

    void update(Project project);

    void deleteById(UUID projectId);
}
