package com.knowledgehub.service;

import com.knowledgehub.domain.Category;
import com.knowledgehub.domain.Project;
import com.knowledgehub.domain.ProjectMember;
import com.knowledgehub.domain.Resource;
import com.knowledgehub.domain.ResourceType;
import com.knowledgehub.domain.Role;
import com.knowledgehub.domain.UserContext;
import com.knowledgehub.exception.AccessDeniedException;
import com.knowledgehub.exception.ValidationException;
import com.knowledgehub.repository.CategoryRepository;
import com.knowledgehub.repository.ProjectMemberRepository;
import com.knowledgehub.repository.ProjectRepository;
import com.knowledgehub.repository.ResourceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResourceServiceTest {

    @Mock
    private ResourceRepository resourceRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private ProjectMemberRepository memberRepository;

    private ResourceService resourceService;
    private UUID projectId;
    private UUID categoryId;
    private UUID koId;
    private UserContext koCaller;

    @BeforeEach
    void setUp() {
        resourceService = new ResourceService(
                resourceRepository,
                categoryRepository,
                projectRepository,
                memberRepository,
                new AccessControl(memberRepository)
        );
        projectId = UUID.randomUUID();
        categoryId = UUID.randomUUID();
        koId = UUID.randomUUID();
        koCaller = new UserContext(koId, "Owner", "ko@test.com", false);
    }

    @Test
    void knowledgeOwnerCanAddResource() {
        when(memberRepository.findByProjectAndUser(projectId, koId))
                .thenReturn(Optional.of(
                        new ProjectMember(projectId, koId, Role.KNOWLEDGE_OWNER, koId, Instant.now())));
        when(categoryRepository.findById(projectId, categoryId))
                .thenReturn(Optional.of(new Category(categoryId, projectId, "Setup")));
        when(resourceRepository.save(any(Resource.class))).thenAnswer(inv -> inv.getArgument(0));

        Resource saved = resourceService.addResource(
                koCaller, projectId, categoryId, "Local Setup", "Guide", ResourceType.DOCUMENT, "https://docs.test");

        assertEquals("Local Setup", saved.title());
        assertEquals(koId, saved.ownerId());
        assertEquals(LocalDate.now(), saved.lastReviewed());
    }

    @Test
    void newJoinerCannotAddResource() {
        UUID njId = UUID.randomUUID();
        UserContext njCaller = new UserContext(njId, "Joiner", "nj@test.com", false);
        when(memberRepository.findByProjectAndUser(projectId, njId))
                .thenReturn(Optional.of(new ProjectMember(projectId, njId, Role.NEW_JOINER, koId, Instant.now())));

        assertThrows(AccessDeniedException.class, () -> resourceService.addResource(
                njCaller, projectId, categoryId, "Title", "Desc", ResourceType.DOCUMENT, "https://link"));
    }

    @Test
    void nonOwnerKnowledgeOwnerCannotUpdateAnotherOwnersResource() {
        UUID otherOwnerId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        when(memberRepository.findByProjectAndUser(projectId, koId))
                .thenReturn(Optional.of(
                        new ProjectMember(projectId, koId, Role.KNOWLEDGE_OWNER, koId, Instant.now())));
        when(resourceRepository.findById(projectId, resourceId))
                .thenReturn(Optional.of(new Resource(
                        resourceId, projectId, categoryId, otherOwnerId,
                        "Title", "Desc", ResourceType.DOCUMENT, "https://link",
                        LocalDate.now(), Instant.now(), Instant.now())));

        assertThrows(AccessDeniedException.class, () -> resourceService.updateResource(
                koCaller, projectId, resourceId, categoryId, "New", "Desc", ResourceType.DOCUMENT, "https://link"));
    }

    @Test
    void dueForReviewCalculatedFromProjectInterval() {
        Project project = new Project(projectId, "Hub", "", 90, Instant.now());
        Resource overdue = new Resource(
                UUID.randomUUID(), projectId, categoryId, koId, "Old", "", ResourceType.DOCUMENT, "https://a",
                LocalDate.now().minusDays(91), Instant.now(), Instant.now());
        Resource fresh = new Resource(
                UUID.randomUUID(), projectId, categoryId, koId, "Fresh", "", ResourceType.DOCUMENT, "https://b",
                LocalDate.now().minusDays(10), Instant.now(), Instant.now());

        assertTrue(resourceService.isDueForReview(overdue, project));
        assertFalse(resourceService.isDueForReview(fresh, project));
    }

    @Test
    void adminCannotAssignNewJoinerAsResourceOwner() {
        UUID adminId = UUID.randomUUID();
        UUID njId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        UserContext adminCaller = new UserContext(adminId, "Admin", "admin@test.com", false);

        when(memberRepository.findByProjectAndUser(projectId, adminId))
                .thenReturn(Optional.of(new ProjectMember(projectId, adminId, Role.ADMIN, adminId, Instant.now())));
        when(resourceRepository.findById(projectId, resourceId))
                .thenReturn(Optional.of(new Resource(
                        resourceId, projectId, categoryId, adminId,
                        "Title", "Desc", ResourceType.DOCUMENT, "https://link",
                        LocalDate.now(), Instant.now(), Instant.now())));
        when(memberRepository.findByProjectAndUser(projectId, njId))
                .thenReturn(Optional.of(
                        new ProjectMember(projectId, njId, Role.NEW_JOINER, adminId, Instant.now())));

        assertThrows(ValidationException.class,
                () -> resourceService.assignOwner(adminCaller, projectId, resourceId, njId));
    }

    @Test
    void markAsReviewedUpdatesLastReviewedToToday() {
        UUID resourceId = UUID.randomUUID();
        when(memberRepository.findByProjectAndUser(projectId, koId))
                .thenReturn(Optional.of(
                        new ProjectMember(projectId, koId, Role.KNOWLEDGE_OWNER, koId, Instant.now())));
        when(resourceRepository.findById(projectId, resourceId))
                .thenReturn(Optional.of(new Resource(
                        resourceId, projectId, categoryId, koId,
                        "Title", "Desc", ResourceType.DOCUMENT, "https://link",
                        LocalDate.now().minusDays(100), Instant.now(), Instant.now())));

        resourceService.markAsReviewed(koCaller, projectId, resourceId);

        verify(resourceRepository).updateLastReviewed(projectId, resourceId, LocalDate.now());
    }
}
