package com.knowledgehub.api.controller;

import com.knowledgehub.api.dto.AuthDtos.MessageResponse;
import com.knowledgehub.api.dto.KnowledgeDtos.AssignOwnerRequest;
import com.knowledgehub.api.dto.KnowledgeDtos.ResourceRequest;
import com.knowledgehub.api.dto.KnowledgeDtos.ResourceResponse;
import com.knowledgehub.api.security.CurrentUser;
import com.knowledgehub.domain.Category;
import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.PageResult;
import com.knowledgehub.domain.Project;
import com.knowledgehub.domain.Resource;
import com.knowledgehub.domain.ResourceType;
import com.knowledgehub.domain.User;
import com.knowledgehub.repository.CategoryRepository;
import com.knowledgehub.repository.ProjectRepository;
import com.knowledgehub.repository.UserRepository;
import com.knowledgehub.service.ResourceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * REST endpoints for project-scoped knowledge resources, search, ownership, and review tracking.
 */
@RestController
@RequestMapping("/api/v1/projects/{projectId}/resources")
public class ResourceController {

    private final ResourceService resourceService;
    private final ProjectRepository projectRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public ResourceController(
            ResourceService resourceService,
            ProjectRepository projectRepository,
            CategoryRepository categoryRepository,
            UserRepository userRepository) {
        this.resourceService = resourceService;
        this.projectRepository = projectRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public PageResult<ResourceResponse> searchResources(
            @PathVariable UUID projectId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) ResourceType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PageResult<Resource> result = resourceService.searchResources(
                CurrentUser.get(),
                projectId,
                keyword,
                categoryId,
                type,
                new PageRequest(page, size)
        );
        return enrichPage(projectId, result);
    }

    @GetMapping("/mine")
    public PageResult<ResourceResponse> listMyResources(
            @PathVariable UUID projectId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return enrichPage(projectId,
                resourceService.listMyResources(CurrentUser.get(), projectId, new PageRequest(page, size)));
    }

    @GetMapping("/due-for-review")
    public PageResult<ResourceResponse> listDueForReview(
            @PathVariable UUID projectId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return enrichPage(projectId,
                resourceService.listDueForReview(CurrentUser.get(), projectId, new PageRequest(page, size)));
    }

    @GetMapping("/unowned")
    public PageResult<ResourceResponse> listUnowned(
            @PathVariable UUID projectId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return enrichPage(projectId,
                resourceService.listResourcesWithoutOwner(CurrentUser.get(), projectId, new PageRequest(page, size)));
    }

    @GetMapping("/{resourceId}")
    public ResourceResponse getResource(
            @PathVariable UUID projectId,
            @PathVariable UUID resourceId) {
        Resource resource = resourceService.getResource(CurrentUser.get(), projectId, resourceId);
        Project project = projectRepository.findById(projectId).orElse(null);
        return toResponse(projectId, project, resource);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResourceResponse addResource(
            @PathVariable UUID projectId,
            @Valid @RequestBody ResourceRequest request) {
        Resource resource = resourceService.addResource(
                CurrentUser.get(),
                projectId,
                request.categoryId(),
                request.title(),
                request.description(),
                request.type(),
                request.link()
        );
        Project project = projectRepository.findById(projectId).orElse(null);
        return toResponse(projectId, project, resource);
    }

    @PutMapping("/{resourceId}")
    public ResourceResponse updateResource(
            @PathVariable UUID projectId,
            @PathVariable UUID resourceId,
            @Valid @RequestBody ResourceRequest request) {
        Resource resource = resourceService.updateResource(
                CurrentUser.get(),
                projectId,
                resourceId,
                request.categoryId(),
                request.title(),
                request.description(),
                request.type(),
                request.link()
        );
        Project project = projectRepository.findById(projectId).orElse(null);
        return toResponse(projectId, project, resource);
    }

    @PutMapping("/{resourceId}/owner")
    public MessageResponse assignOwner(
            @PathVariable UUID projectId,
            @PathVariable UUID resourceId,
            @Valid @RequestBody AssignOwnerRequest request) {
        resourceService.assignOwner(CurrentUser.get(), projectId, resourceId, request.ownerId());
        return new MessageResponse("Resource owner updated");
    }

    @PutMapping("/{resourceId}/review")
    public MessageResponse markReviewed(
            @PathVariable UUID projectId,
            @PathVariable UUID resourceId) {
        resourceService.markAsReviewed(CurrentUser.get(), projectId, resourceId);
        return new MessageResponse("Resource marked as reviewed");
    }

    @DeleteMapping("/{resourceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteResource(
            @PathVariable UUID projectId,
            @PathVariable UUID resourceId) {
        resourceService.deleteResource(CurrentUser.get(), projectId, resourceId);
    }

    private PageResult<ResourceResponse> enrichPage(UUID projectId, PageResult<Resource> page) {
        Project project = projectRepository.findById(projectId).orElse(null);
        List<ResourceResponse> items = page.items().stream()
                .map(r -> toResponse(projectId, project, r))
                .toList();
        return new PageResult<>(items, page.page(), page.size(), page.totalElements());
    }

    private ResourceResponse toResponse(UUID projectId, Project project, Resource r) {
        String categoryName = categoryRepository.findById(projectId, r.categoryId())
                .map(Category::name)
                .orElse("(unknown)");
        User owner = r.ownerId() == null ? null : userRepository.findById(r.ownerId()).orElse(null);
        boolean due = project != null && resourceService.isDueForReview(r, project);
        java.time.LocalDate nextReviewDate = project != null
                ? r.lastReviewed().plusDays(project.reviewIntervalDays())
                : r.lastReviewed().plusDays(90);
        return new ResourceResponse(
                r.id(),
                r.projectId(),
                r.categoryId(),
                categoryName,
                r.ownerId(),
                owner != null ? owner.name() : "(unassigned)",
                owner != null ? owner.email() : "",
                r.title(),
                r.description(),
                r.type(),
                r.link(),
                r.lastReviewed(),
                nextReviewDate,
                due,
                r.createdAt(),
                r.updatedAt()
        );
    }
}
