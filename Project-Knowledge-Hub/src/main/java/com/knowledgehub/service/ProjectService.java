package com.knowledgehub.service;

import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.PageResult;
import com.knowledgehub.domain.Project;
import com.knowledgehub.domain.ProjectMember;
import com.knowledgehub.domain.Role;
import com.knowledgehub.domain.UserContext;
import com.knowledgehub.exception.ConflictException;
import com.knowledgehub.exception.NotFoundException;
import com.knowledgehub.exception.ValidationException;
import com.knowledgehub.repository.ProjectMemberRepository;
import com.knowledgehub.repository.ProjectRepository;
import com.knowledgehub.repository.TransactionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.UUID;

/**
 * Manages projects and project membership roles.
 */
public class ProjectService {

    private static final Logger LOG = LoggerFactory.getLogger(ProjectService.class);

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository memberRepository;
    private final TransactionManager txManager;
    private final AccessControl accessControl;
    private final int defaultReviewIntervalDays;

    public ProjectService(
            ProjectRepository projectRepository,
            ProjectMemberRepository memberRepository,
            TransactionManager txManager,
            AccessControl accessControl,
            int defaultReviewIntervalDays) {
        this.projectRepository = projectRepository;
        this.memberRepository = memberRepository;
        this.txManager = txManager;
        this.accessControl = accessControl;
        this.defaultReviewIntervalDays = defaultReviewIntervalDays;
    }

    /**
     * Creates a new project and assigns the caller as its {@code ADMIN}.
     */
    public Project createProject(UserContext caller, String name, String description, Integer reviewIntervalDays) {
        accessControl.requireActivePassword(caller);
        if (name == null || name.isBlank()) {
            throw new ValidationException("Project name is required.");
        }
        int interval = reviewIntervalDays != null ? reviewIntervalDays : defaultReviewIntervalDays;
        if (interval <= 0) {
            throw new ValidationException("Review interval must be greater than zero.");
        }

        return txManager.inTransaction(() -> {
            Project project = projectRepository.save(new Project(
                    UUID.randomUUID(),
                    name.trim(),
                    description == null ? "" : description.trim(),
                    interval,
                    Instant.now()
            ));
            memberRepository.save(new ProjectMember(
                    project.id(),
                    caller.userId(),
                    Role.ADMIN,
                    caller.userId(),
                    Instant.now()
            ));
            LOG.info("Created projectId={} by userId={}", project.id(), caller.userId());
            return project;
        });
    }

    public PageResult<Project> listMyProjects(UserContext caller, PageRequest pageRequest) {
        accessControl.requireActivePassword(caller);
        return projectRepository.findByMemberUserId(caller.userId(), pageRequest);
    }

    public Project getProject(UserContext caller, UUID projectId) {
        accessControl.requireMember(caller, projectId);
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Project not found."));
    }

    public Project updateProject(
            UserContext caller,
            UUID projectId,
            String name,
            String description,
            Integer reviewIntervalDays) {
        accessControl.requireRole(caller, projectId, Role.ADMIN);
        Project existing = projectRepository.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Project not found."));
        if (name == null || name.isBlank()) {
            throw new ValidationException("Project name is required.");
        }
        int interval = reviewIntervalDays != null ? reviewIntervalDays : existing.reviewIntervalDays();
        if (interval <= 0) {
            throw new ValidationException("Review interval must be greater than zero.");
        }
        Project updated = new Project(
                existing.id(),
                name.trim(),
                description == null ? "" : description.trim(),
                interval,
                existing.createdAt()
        );
        projectRepository.update(updated);
        return updated;
    }

    public void deleteProject(UserContext caller, UUID projectId) {
        accessControl.requireRole(caller, projectId, Role.ADMIN);
        projectRepository.deleteById(projectId);
        LOG.info("Deleted projectId={} by userId={}", projectId, caller.userId());
    }

    public PageResult<ProjectMember> listMembers(UserContext caller, UUID projectId, PageRequest pageRequest) {
        accessControl.requireMember(caller, projectId);
        return memberRepository.findByProjectId(projectId, pageRequest);
    }

    public void changeMemberRole(UserContext caller, UUID projectId, UUID targetUserId, Role newRole) {
        accessControl.requireRole(caller, projectId, Role.ADMIN);
        if (newRole == null) {
            throw new ValidationException("Role is required.");
        }
        ProjectMember target = memberRepository.findByProjectAndUser(projectId, targetUserId)
                .orElseThrow(() -> new NotFoundException("Member not found in this project."));
        if (target.role() == Role.ADMIN && newRole != Role.ADMIN && memberRepository.countAdmins(projectId) <= 1) {
            throw new ConflictException("Cannot demote the last Administrator of a project.");
        }
        memberRepository.updateRole(projectId, targetUserId, newRole);
        LOG.info("Changed role of userId={} in projectId={} to {} by caller={}",
                targetUserId, projectId, newRole, caller.userId());
    }

    public void removeMember(UserContext caller, UUID projectId, UUID targetUserId) {
        accessControl.requireRole(caller, projectId, Role.ADMIN);
        ProjectMember target = memberRepository.findByProjectAndUser(projectId, targetUserId)
                .orElseThrow(() -> new NotFoundException("Member not found in this project."));
        if (target.role() == Role.ADMIN && memberRepository.countAdmins(projectId) <= 1) {
            throw new ConflictException("Cannot remove the last Administrator of a project.");
        }
        memberRepository.delete(projectId, targetUserId);
        LOG.info("Removed userId={} from projectId={} by caller={}", targetUserId, projectId, caller.userId());
    }
}
