package com.knowledgehub.api.controller;

import com.knowledgehub.api.dto.AuthDtos.MessageResponse;
import com.knowledgehub.api.dto.KnowledgeDtos.ChecklistItemRequest;
import com.knowledgehub.api.dto.KnowledgeDtos.ChecklistItemResponse;
import com.knowledgehub.api.security.CurrentUser;
import com.knowledgehub.domain.ChecklistItem;
import com.knowledgehub.domain.ChecklistItemStatus;
import com.knowledgehub.domain.MemberProgress;
import com.knowledgehub.domain.Resource;
import com.knowledgehub.repository.ResourceRepository;
import com.knowledgehub.service.ChecklistService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * REST endpoints for project onboarding checklists and per-user completion progress.
 */
@RestController
@RequestMapping("/api/v1/projects/{projectId}/checklist")
public class ChecklistController {

    private final ChecklistService checklistService;
    private final ResourceRepository resourceRepository;

    public ChecklistController(ChecklistService checklistService, ResourceRepository resourceRepository) {
        this.checklistService = checklistService;
        this.resourceRepository = resourceRepository;
    }

    @GetMapping
    public List<ChecklistItemResponse> getChecklist(@PathVariable UUID projectId) {
        List<ChecklistItemStatus> items = checklistService.getChecklist(CurrentUser.get(), projectId);
        return items.stream()
                .map(item -> {
                    Resource linked = item.resourceId() == null ? null
                            : resourceRepository.findById(projectId, item.resourceId()).orElse(null);
                    return new ChecklistItemResponse(
                            item.id(),
                            item.projectId(),
                            item.position(),
                            item.title(),
                            item.resourceId(),
                            linked != null ? linked.title() : null,
                            linked != null ? linked.link() : null,
                            item.completed()
                    );
                })
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ChecklistItem addItem(
            @PathVariable UUID projectId,
            @Valid @RequestBody ChecklistItemRequest request) {
        return checklistService.addItem(
                CurrentUser.get(),
                projectId,
                request.position(),
                request.title(),
                request.resourceId()
        );
    }

    @PutMapping("/{itemId}")
    public ChecklistItem updateItem(
            @PathVariable UUID projectId,
            @PathVariable UUID itemId,
            @Valid @RequestBody ChecklistItemRequest request) {
        return checklistService.updateItem(
                CurrentUser.get(),
                projectId,
                itemId,
                request.position(),
                request.title(),
                request.resourceId()
        );
    }

    @DeleteMapping("/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteItem(
            @PathVariable UUID projectId,
            @PathVariable UUID itemId) {
        checklistService.deleteItem(CurrentUser.get(), projectId, itemId);
    }

    @PostMapping("/{itemId}/complete")
    public MessageResponse markComplete(
            @PathVariable UUID projectId,
            @PathVariable UUID itemId) {
        checklistService.markComplete(CurrentUser.get(), projectId, itemId);
        return new MessageResponse("Checklist task marked complete");
    }

    @DeleteMapping("/{itemId}/complete")
    public MessageResponse unmarkComplete(
            @PathVariable UUID projectId,
            @PathVariable UUID itemId) {
        checklistService.unmarkComplete(CurrentUser.get(), projectId, itemId);
        return new MessageResponse("Checklist task marked incomplete");
    }

    @GetMapping("/progress")
    public List<MemberProgress> getTeamProgress(@PathVariable UUID projectId) {
        return checklistService.getTeamProgress(CurrentUser.get(), projectId);
    }
}
