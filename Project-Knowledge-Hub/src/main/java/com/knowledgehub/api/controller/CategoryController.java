package com.knowledgehub.api.controller;

import com.knowledgehub.api.dto.AuthDtos.MessageResponse;
import com.knowledgehub.api.dto.KnowledgeDtos.CategoryRequest;
import com.knowledgehub.api.dto.KnowledgeDtos.MergeCategoryRequest;
import com.knowledgehub.api.security.CurrentUser;
import com.knowledgehub.domain.Category;
import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.PageResult;
import com.knowledgehub.service.CategoryService;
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

import java.util.UUID;

/**
 * REST endpoints for project-scoped knowledge categories.
 */
@RestController
@RequestMapping("/api/v1/projects/{projectId}/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public PageResult<Category> listCategories(
            @PathVariable UUID projectId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return categoryService.listCategories(CurrentUser.get(), projectId, new PageRequest(page, size));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Category addCategory(
            @PathVariable UUID projectId,
            @Valid @RequestBody CategoryRequest request) {
        return categoryService.addCategory(CurrentUser.get(), projectId, request.name());
    }

    @PutMapping("/{categoryId}")
    public MessageResponse renameCategory(
            @PathVariable UUID projectId,
            @PathVariable UUID categoryId,
            @Valid @RequestBody CategoryRequest request) {
        categoryService.renameCategory(CurrentUser.get(), projectId, categoryId, request.name());
        return new MessageResponse("Category renamed successfully");
    }

    @PostMapping("/{categoryId}/merge")
    public MessageResponse mergeCategory(
            @PathVariable UUID projectId,
            @PathVariable UUID categoryId,
            @Valid @RequestBody MergeCategoryRequest request) {
        categoryService.mergeCategories(CurrentUser.get(), projectId, categoryId, request.targetCategoryId());
        return new MessageResponse("Category merged successfully");
    }

    @DeleteMapping("/{categoryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(
            @PathVariable UUID projectId,
            @PathVariable UUID categoryId) {
        categoryService.deleteCategory(CurrentUser.get(), projectId, categoryId);
    }
}
