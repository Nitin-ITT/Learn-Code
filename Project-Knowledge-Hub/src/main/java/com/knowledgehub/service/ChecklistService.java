package com.knowledgehub.service;

import com.knowledgehub.domain.ChecklistItem;
import com.knowledgehub.domain.ChecklistItemStatus;
import com.knowledgehub.domain.MemberProgress;
import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.ProjectMember;
import com.knowledgehub.domain.Role;
import com.knowledgehub.domain.User;
import com.knowledgehub.domain.UserContext;
import com.knowledgehub.domain.UserProgress;
import com.knowledgehub.exception.NotFoundException;
import com.knowledgehub.exception.ValidationException;
import com.knowledgehub.repository.ChecklistRepository;
import com.knowledgehub.repository.ProjectMemberRepository;
import com.knowledgehub.repository.ResourceRepository;
import com.knowledgehub.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Manages ordered onboarding checklist tasks and per-user completion tracking.
 */
public class ChecklistService {

    private static final Logger LOG = LoggerFactory.getLogger(ChecklistService.class);

    private final ChecklistRepository checklistRepository;
    private final ResourceRepository resourceRepository;
    private final ProjectMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final AccessControl accessControl;

    public ChecklistService(
            ChecklistRepository checklistRepository,
            ResourceRepository resourceRepository,
            ProjectMemberRepository memberRepository,
            UserRepository userRepository,
            AccessControl accessControl) {
        this.checklistRepository = checklistRepository;
        this.resourceRepository = resourceRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.accessControl = accessControl;
    }

    public ChecklistItem addItem(
            UserContext caller,
            UUID projectId,
            int position,
            String title,
            UUID resourceId) {
        accessControl.requireRole(caller, projectId, Role.ADMIN);
        validateItem(projectId, position, title, resourceId);

        ChecklistItem item = checklistRepository.saveItem(new ChecklistItem(
                UUID.randomUUID(),
                projectId,
                position,
                title.trim(),
                resourceId
        ));
        LOG.info("Added checklist itemId={} to projectId={} by userId={}", item.id(), projectId, caller.userId());
        return item;
    }

    public ChecklistItem updateItem(
            UserContext caller,
            UUID projectId,
            UUID itemId,
            int position,
            String title,
            UUID resourceId) {
        accessControl.requireRole(caller, projectId, Role.ADMIN);
        checklistRepository.findItemById(projectId, itemId)
                .orElseThrow(() -> new NotFoundException("Checklist item not found in this project."));
        validateItem(projectId, position, title, resourceId);

        ChecklistItem updated = new ChecklistItem(itemId, projectId, position, title.trim(), resourceId);
        checklistRepository.updateItem(updated);
        LOG.info("Updated checklist itemId={} in projectId={} by userId={}", itemId, projectId, caller.userId());
        return updated;
    }

    public void deleteItem(UserContext caller, UUID projectId, UUID itemId) {
        accessControl.requireRole(caller, projectId, Role.ADMIN);
        checklistRepository.findItemById(projectId, itemId)
                .orElseThrow(() -> new NotFoundException("Checklist item not found in this project."));
        checklistRepository.deleteItem(projectId, itemId);
        LOG.info("Deleted checklist itemId={} from projectId={} by userId={}", itemId, projectId, caller.userId());
    }

    public List<ChecklistItemStatus> getChecklist(UserContext caller, UUID projectId) {
        accessControl.requireMember(caller, projectId);
        List<ChecklistItem> items = checklistRepository.findItemsByProjectId(projectId);
        Set<UUID> completedIds = checklistRepository.findCompletedItemIds(projectId, caller.userId());
        return items.stream()
                .map(item -> new ChecklistItemStatus(
                        item.id(),
                        item.projectId(),
                        item.position(),
                        item.title(),
                        item.resourceId(),
                        completedIds.contains(item.id())
                ))
                .toList();
    }

    public void markComplete(UserContext caller, UUID projectId, UUID itemId) {
        accessControl.requireRole(caller, projectId, Role.NEW_JOINER);
        checklistRepository.findItemById(projectId, itemId)
                .orElseThrow(() -> new NotFoundException("Checklist item not found in this project."));
        checklistRepository.markComplete(new UserProgress(caller.userId(), itemId, Instant.now()));
        LOG.info("Marked checklist itemId={} complete for userId={}", itemId, caller.userId());
    }

    public void unmarkComplete(UserContext caller, UUID projectId, UUID itemId) {
        accessControl.requireRole(caller, projectId, Role.NEW_JOINER);
        checklistRepository.findItemById(projectId, itemId)
                .orElseThrow(() -> new NotFoundException("Checklist item not found in this project."));
        checklistRepository.unmarkComplete(itemId, caller.userId());
        LOG.info("Unmarked checklist itemId={} for userId={}", itemId, caller.userId());
    }

    /**
     * Returns onboarding checklist completion progress for every member in the project.
     */
    public List<MemberProgress> getTeamProgress(UserContext caller, UUID projectId) {
        accessControl.requireRole(caller, projectId, Role.KNOWLEDGE_OWNER, Role.ADMIN);
        int totalItems = checklistRepository.findItemsByProjectId(projectId).size();
        List<ProjectMember> members = memberRepository.findByProjectId(projectId, new PageRequest(0, 100)).items();
        return members.stream()
                .map(m -> {
                    User user = userRepository.findById(m.userId()).orElse(null);
                    int completed = checklistRepository.findCompletedItemIds(projectId, m.userId()).size();
                    int pct = totalItems == 0 ? 0 : (int) Math.round((completed * 100.0) / totalItems);
                    return new MemberProgress(
                            m.userId(),
                            user != null ? user.name() : "(unknown)",
                            user != null ? user.email() : "",
                            m.role(),
                            completed,
                            totalItems,
                            pct
                    );
                })
                .toList();
    }

    private void validateItem(UUID projectId, int position, String title, UUID resourceId) {
        if (position <= 0) {
            throw new ValidationException("Checklist position must be greater than zero.");
        }
        if (title == null || title.isBlank()) {
            throw new ValidationException("Checklist item title is required.");
        }
        if (resourceId != null && resourceRepository.findById(projectId, resourceId).isEmpty()) {
            throw new ValidationException("Linked resource must belong to this project.");
        }
    }
}
