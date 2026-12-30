package com.knowledgehub.service;

import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.PageResult;
import com.knowledgehub.domain.Project;
import com.knowledgehub.domain.ProjectMember;
import com.knowledgehub.domain.Resource;
import com.knowledgehub.domain.ResourceType;
import com.knowledgehub.domain.Role;
import com.knowledgehub.domain.UserContext;
import com.knowledgehub.exception.AccessDeniedException;
import com.knowledgehub.exception.NotFoundException;
import com.knowledgehub.exception.ValidationException;
import com.knowledgehub.repository.CategoryRepository;
import com.knowledgehub.repository.ProjectMemberRepository;
import com.knowledgehub.repository.ProjectRepository;
import com.knowledgehub.repository.ResourceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Manages knowledge resources, search/filtering, ownership, and review tracking.
 */
public class ResourceService {

    private static final Logger LOG = LoggerFactory.getLogger(ResourceService.class);

    private final ResourceRepository resourceRepository;
    private final CategoryRepository categoryRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository memberRepository;
    private final AccessControl accessControl;

    public ResourceService(
            ResourceRepository resourceRepository,
            CategoryRepository categoryRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository memberRepository,
            AccessControl accessControl) {
        this.resourceRepository = resourceRepository;
        this.categoryRepository = categoryRepository;
        this.projectRepository = projectRepository;
        this.memberRepository = memberRepository;
        this.accessControl = accessControl;
    }

    public Resource addResource(
            UserContext caller,
            UUID projectId,
            UUID categoryId,
            String title,
            String description,
            ResourceType type,
            String link) {
        accessControl.requireRole(caller, projectId, Role.KNOWLEDGE_OWNER, Role.ADMIN);
        validateResourceFields(projectId, categoryId, title, type, link);

        Instant now = Instant.now();
        Resource resource = resourceRepository.save(new Resource(
                UUID.randomUUID(),
                projectId,
                categoryId,
                caller.userId(),
                title.trim(),
                description == null ? "" : description.trim(),
                type,
                link.trim(),
                LocalDate.now(),
                now,
                now
        ));
        LOG.info("Added resourceId={} in projectId={} by userId={}", resource.id(), projectId, caller.userId());
        return resource;
    }

    public Resource updateResource(
            UserContext caller,
            UUID projectId,
            UUID resourceId,
            UUID categoryId,
            String title,
            String description,
            ResourceType type,
            String link) {
        ProjectMember member = accessControl.requireMember(caller, projectId);
        Resource existing = resourceRepository.findById(projectId, resourceId)
                .orElseThrow(() -> new NotFoundException("Resource not found in this project."));

        requireOwnerOrAdmin(member, existing);
        validateResourceFields(projectId, categoryId, title, type, link);

        Resource updated = new Resource(
                existing.id(),
                existing.projectId(),
                categoryId,
                existing.ownerId(),
                title.trim(),
                description == null ? "" : description.trim(),
                type,
                link.trim(),
                existing.lastReviewed(),
                existing.createdAt(),
                Instant.now()
        );
        resourceRepository.update(updated);
        LOG.info("Updated resourceId={} in projectId={} by userId={}", resourceId, projectId, caller.userId());
        return updated;
    }

    public void deleteResource(UserContext caller, UUID projectId, UUID resourceId) {
        ProjectMember member = accessControl.requireMember(caller, projectId);
        Resource existing = resourceRepository.findById(projectId, resourceId)
                .orElseThrow(() -> new NotFoundException("Resource not found in this project."));
        requireOwnerOrAdmin(member, existing);
        resourceRepository.deleteById(projectId, resourceId);
        LOG.info("Deleted resourceId={} in projectId={} by userId={}", resourceId, projectId, caller.userId());
    }

    public Resource getResource(UserContext caller, UUID projectId, UUID resourceId) {
        accessControl.requireMember(caller, projectId);
        return resourceRepository.findById(projectId, resourceId)
                .orElseThrow(() -> new NotFoundException("Resource not found in this project."));
    }

    public PageResult<Resource> searchResources(
            UserContext caller,
            UUID projectId,
            String keyword,
            UUID categoryId,
            ResourceType type,
            PageRequest pageRequest) {
        accessControl.requireMember(caller, projectId);
        return resourceRepository.search(projectId, keyword, categoryId, type, pageRequest);
    }

    public PageResult<Resource> listMyResources(UserContext caller, UUID projectId, PageRequest pageRequest) {
        accessControl.requireRole(caller, projectId, Role.KNOWLEDGE_OWNER, Role.ADMIN);
        return resourceRepository.findByOwner(projectId, caller.userId(), pageRequest);
    }

    public PageResult<Resource> listDueForReview(UserContext caller, UUID projectId, PageRequest pageRequest) {
        ProjectMember member = accessControl.requireRole(caller, projectId, Role.KNOWLEDGE_OWNER, Role.ADMIN);
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Project not found."));
        LocalDate cutoffDate = LocalDate.now().minusDays(project.reviewIntervalDays());
        UUID ownerFilter = member.role() == Role.ADMIN ? null : caller.userId();
        return resourceRepository.findDueForReview(projectId, cutoffDate, ownerFilter, pageRequest);
    }

    public PageResult<Resource> listResourcesWithoutOwner(UserContext caller, UUID projectId, PageRequest pageRequest) {
        accessControl.requireRole(caller, projectId, Role.ADMIN);
        return resourceRepository.findWithoutOwner(projectId, pageRequest);
    }

    public void assignOwner(UserContext caller, UUID projectId, UUID resourceId, UUID newOwnerId) {
        accessControl.requireRole(caller, projectId, Role.ADMIN);
        resourceRepository.findById(projectId, resourceId)
                .orElseThrow(() -> new NotFoundException("Resource not found in this project."));
        ProjectMember targetMember = memberRepository.findByProjectAndUser(projectId, newOwnerId)
                .orElseThrow(() -> new NotFoundException("Target owner is not a member of this project."));
        if (targetMember.role() == Role.NEW_JOINER) {
            throw new ValidationException("A New Joiner cannot own a resource.");
        }
        resourceRepository.updateOwner(projectId, resourceId, newOwnerId);
        LOG.info("Assigned ownerId={} to resourceId={} in projectId={} by userId={}",
                newOwnerId, resourceId, projectId, caller.userId());
    }

    public void markAsReviewed(UserContext caller, UUID projectId, UUID resourceId) {
        ProjectMember member = accessControl.requireRole(caller, projectId, Role.KNOWLEDGE_OWNER, Role.ADMIN);
        Resource existing = resourceRepository.findById(projectId, resourceId)
                .orElseThrow(() -> new NotFoundException("Resource not found in this project."));
        requireOwnerOrAdmin(member, existing);
        resourceRepository.updateLastReviewed(projectId, resourceId, LocalDate.now());
        LOG.info("Marked resourceId={} as reviewed by userId={}", resourceId, caller.userId());
    }

    /**
     * Computes the due-for-review flag dynamically from {@code lastReviewed} and the project's review interval.
     */
    public boolean isDueForReview(Resource resource, Project project) {
        LocalDate cutoff = LocalDate.now().minusDays(project.reviewIntervalDays());
        return resource.lastReviewed().isBefore(cutoff);
    }

    private void validateResourceFields(
            UUID projectId,
            UUID categoryId,
            String title,
            ResourceType type,
            String link) {
        if (title == null || title.isBlank()) {
            throw new ValidationException("Resource title is required.");
        }
        if (type == null) {
            throw new ValidationException("Resource type is required.");
        }
        if (link == null || link.isBlank()) {
            throw new ValidationException("Resource link is required.");
        }
        if (categoryId == null || categoryRepository.findById(projectId, categoryId).isEmpty()) {
            throw new ValidationException("Category must belong to this project.");
        }
    }

    private void requireOwnerOrAdmin(ProjectMember member, Resource resource) {
        if (member.role() == Role.ADMIN) {
            return;
        }
        if (!Objects.equals(resource.ownerId(), member.userId())) {
            throw new AccessDeniedException("Only the resource owner or an Administrator can modify this resource.");
        }
    }
}
