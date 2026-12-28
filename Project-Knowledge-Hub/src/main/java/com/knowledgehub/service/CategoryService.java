package com.knowledgehub.service;

import com.knowledgehub.domain.Category;
import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.PageResult;
import com.knowledgehub.domain.Role;
import com.knowledgehub.domain.UserContext;
import com.knowledgehub.exception.ConflictException;
import com.knowledgehub.exception.NotFoundException;
import com.knowledgehub.exception.ValidationException;
import com.knowledgehub.repository.CategoryRepository;
import com.knowledgehub.repository.ResourceRepository;
import com.knowledgehub.repository.TransactionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

/**
 * Manages knowledge categories within a project.
 */
public class CategoryService {

    private static final Logger LOG = LoggerFactory.getLogger(CategoryService.class);

    private final CategoryRepository categoryRepository;
    private final ResourceRepository resourceRepository;
    private final TransactionManager txManager;
    private final AccessControl accessControl;

    public CategoryService(
            CategoryRepository categoryRepository,
            ResourceRepository resourceRepository,
            TransactionManager txManager,
            AccessControl accessControl) {
        this.categoryRepository = categoryRepository;
        this.resourceRepository = resourceRepository;
        this.txManager = txManager;
        this.accessControl = accessControl;
    }

    public Category addCategory(UserContext caller, UUID projectId, String name) {
        accessControl.requireRole(caller, projectId, Role.KNOWLEDGE_OWNER, Role.ADMIN);
        String trimmed = validateCategoryName(name);
        if (categoryRepository.findByName(projectId, trimmed).isPresent()) {
            throw new ConflictException("A category with that name already exists in this project.");
        }
        Category category = categoryRepository.save(new Category(UUID.randomUUID(), projectId, trimmed));
        LOG.info("Created categoryId={} in projectId={} by userId={}", category.id(), projectId, caller.userId());
        return category;
    }

    public PageResult<Category> listCategories(UserContext caller, UUID projectId, PageRequest pageRequest) {
        accessControl.requireMember(caller, projectId);
        return categoryRepository.findByProjectId(projectId, pageRequest);
    }

    public void renameCategory(UserContext caller, UUID projectId, UUID categoryId, String newName) {
        accessControl.requireRole(caller, projectId, Role.ADMIN);
        String trimmed = validateCategoryName(newName);
        categoryRepository.findById(projectId, categoryId)
                .orElseThrow(() -> new NotFoundException("Category not found in this project."));
        categoryRepository.findByName(projectId, trimmed)
                .filter(existing -> !existing.id().equals(categoryId))
                .ifPresent(existing -> {
                    throw new ConflictException("A category with that name already exists in this project.");
                });
        categoryRepository.rename(projectId, categoryId, trimmed);
        LOG.info("Renamed categoryId={} in projectId={} by userId={}", categoryId, projectId, caller.userId());
    }

    /**
     * Moves all resources from {@code sourceCategoryId} to {@code targetCategoryId} and deletes the source category
     * in a single transaction.
     */
    public void mergeCategories(UserContext caller, UUID projectId, UUID sourceCategoryId, UUID targetCategoryId) {
        accessControl.requireRole(caller, projectId, Role.ADMIN);
        if (sourceCategoryId.equals(targetCategoryId)) {
            throw new ValidationException("Source and target categories must be different.");
        }
        categoryRepository.findById(projectId, sourceCategoryId)
                .orElseThrow(() -> new NotFoundException("Source category not found in this project."));
        categoryRepository.findById(projectId, targetCategoryId)
                .orElseThrow(() -> new NotFoundException("Target category not found in this project."));

        txManager.inTransactionVoid(() -> {
            resourceRepository.reassignCategory(projectId, sourceCategoryId, targetCategoryId);
            categoryRepository.deleteById(projectId, sourceCategoryId);
        });
        LOG.info("Merged categoryId={} into categoryId={} in projectId={} by userId={}",
                sourceCategoryId, targetCategoryId, projectId, caller.userId());
    }

    public void deleteCategory(UserContext caller, UUID projectId, UUID categoryId) {
        accessControl.requireRole(caller, projectId, Role.ADMIN);
        categoryRepository.findById(projectId, categoryId)
                .orElseThrow(() -> new NotFoundException("Category not found in this project."));
        if (resourceRepository.countByCategory(projectId, categoryId) > 0) {
            throw new ConflictException("Cannot delete a category that still has resources. Merge or move them first.");
        }
        categoryRepository.deleteById(projectId, categoryId);
        LOG.info("Deleted categoryId={} in projectId={} by userId={}", categoryId, projectId, caller.userId());
    }

    private String validateCategoryName(String name) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("Category name is required.");
        }
        return name.trim();
    }
}
