package com.knowledgehub.service;

import com.knowledgehub.domain.Category;
import com.knowledgehub.domain.ProjectMember;
import com.knowledgehub.domain.Role;
import com.knowledgehub.domain.UserContext;
import com.knowledgehub.exception.ConflictException;
import com.knowledgehub.repository.CategoryRepository;
import com.knowledgehub.repository.ProjectMemberRepository;
import com.knowledgehub.repository.ResourceRepository;
import com.knowledgehub.repository.TransactionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private ResourceRepository resourceRepository;
    @Mock
    private ProjectMemberRepository memberRepository;

    private CategoryService categoryService;
    private UUID projectId;
    private UUID adminId;
    private UserContext adminCaller;

    @BeforeEach
    void setUp() {
        TransactionManager txManager = new TransactionManager(null) {
            @Override
            public void inTransactionVoid(Runnable work) {
                work.run();
            }
        };
        categoryService = new CategoryService(
                categoryRepository, resourceRepository, txManager, new AccessControl(memberRepository));
        projectId = UUID.randomUUID();
        adminId = UUID.randomUUID();
        adminCaller = new UserContext(adminId, "Admin", "admin@test.com", false);
    }

    @Test
    void addCategoryPreventsDuplicatesInSameProject() {
        when(memberRepository.findByProjectAndUser(projectId, adminId))
                .thenReturn(Optional.of(new ProjectMember(projectId, adminId, Role.ADMIN, adminId, Instant.now())));
        when(categoryRepository.findByName(projectId, "Setup"))
                .thenReturn(Optional.of(new Category(UUID.randomUUID(), projectId, "Setup")));

        assertThrows(ConflictException.class, () -> categoryService.addCategory(adminCaller, projectId, "Setup"));
    }

    @Test
    void mergeCategoriesMovesResourcesAndDeletesSource() {
        UUID sourceId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        when(memberRepository.findByProjectAndUser(projectId, adminId))
                .thenReturn(Optional.of(new ProjectMember(projectId, adminId, Role.ADMIN, adminId, Instant.now())));
        when(categoryRepository.findById(projectId, sourceId))
                .thenReturn(Optional.of(new Category(sourceId, projectId, "Old Setup")));
        when(categoryRepository.findById(projectId, targetId))
                .thenReturn(Optional.of(new Category(targetId, projectId, "Setup")));

        categoryService.mergeCategories(adminCaller, projectId, sourceId, targetId);

        verify(resourceRepository).reassignCategory(projectId, sourceId, targetId);
        verify(categoryRepository).deleteById(projectId, sourceId);
    }

    @Test
    void deleteCategoryBlockedWhenResourcesExist() {
        UUID catId = UUID.randomUUID();
        when(memberRepository.findByProjectAndUser(projectId, adminId))
                .thenReturn(Optional.of(new ProjectMember(projectId, adminId, Role.ADMIN, adminId, Instant.now())));
        when(categoryRepository.findById(projectId, catId))
                .thenReturn(Optional.of(new Category(catId, projectId, "Setup")));
        when(resourceRepository.countByCategory(projectId, catId)).thenReturn(2L);

        assertThrows(ConflictException.class, () -> categoryService.deleteCategory(adminCaller, projectId, catId));
    }

    @Test
    void knowledgeOwnerCanAddCategory() {
        UUID koId = UUID.randomUUID();
        UserContext koCaller = new UserContext(koId, "Owner", "ko@test.com", false);
        when(memberRepository.findByProjectAndUser(projectId, koId))
                .thenReturn(Optional.of(
                        new ProjectMember(projectId, koId, Role.KNOWLEDGE_OWNER, adminId, Instant.now())));
        when(categoryRepository.findByName(projectId, "Architecture")).thenReturn(Optional.empty());
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        Category created = categoryService.addCategory(koCaller, projectId, "Architecture");
        assertEquals("Architecture", created.name());
    }
}
