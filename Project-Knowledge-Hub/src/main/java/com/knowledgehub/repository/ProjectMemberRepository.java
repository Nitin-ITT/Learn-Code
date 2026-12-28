package com.knowledgehub.repository;

import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.PageResult;
import com.knowledgehub.domain.ProjectMember;
import com.knowledgehub.domain.Role;

import java.util.Optional;
import java.util.UUID;

/**
 * Persistence operations for per-project memberships and roles.
 */
public interface ProjectMemberRepository {

    ProjectMember save(ProjectMember member);

    Optional<ProjectMember> findByProjectAndUser(UUID projectId, UUID userId);

    PageResult<ProjectMember> findByProjectId(UUID projectId, PageRequest pageRequest);

    void updateRole(UUID projectId, UUID userId, Role role);

    void delete(UUID projectId, UUID userId);

    long countAdmins(UUID projectId);
}
