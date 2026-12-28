package com.knowledgehub.service;

import com.knowledgehub.domain.ChecklistItem;
import com.knowledgehub.domain.ChecklistItemStatus;
import com.knowledgehub.domain.MemberProgress;
import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.PageResult;
import com.knowledgehub.domain.ProjectMember;
import com.knowledgehub.domain.Role;
import com.knowledgehub.domain.User;
import com.knowledgehub.domain.UserContext;
import com.knowledgehub.domain.UserProgress;
import com.knowledgehub.exception.AccessDeniedException;
import com.knowledgehub.repository.ChecklistRepository;
import com.knowledgehub.repository.ProjectMemberRepository;
import com.knowledgehub.repository.ResourceRepository;
import com.knowledgehub.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChecklistServiceTest {

    @Mock
    private ChecklistRepository checklistRepository;
    @Mock
    private ResourceRepository resourceRepository;
    @Mock
    private ProjectMemberRepository memberRepository;
    @Mock
    private UserRepository userRepository;

    private ChecklistService checklistService;
    private UUID projectId;
    private UUID adminId;
    private UUID njId;
    private UserContext adminCaller;
    private UserContext njCaller;

    @BeforeEach
    void setUp() {
        checklistService = new ChecklistService(
                checklistRepository, resourceRepository, memberRepository, userRepository,
                new AccessControl(memberRepository));
        projectId = UUID.randomUUID();
        adminId = UUID.randomUUID();
        njId = UUID.randomUUID();
        adminCaller = new UserContext(adminId, "Admin", "admin@test.com", false);
        njCaller = new UserContext(njId, "Joiner", "nj@test.com", false);
    }

    @Test
    void newJoinerCanViewChecklistMarkAndUnmarkComplete() {
        UUID item1 = UUID.randomUUID();
        UUID item2 = UUID.randomUUID();
        when(memberRepository.findByProjectAndUser(projectId, njId))
                .thenReturn(Optional.of(new ProjectMember(projectId, njId, Role.NEW_JOINER, adminId, Instant.now())));
        when(checklistRepository.findItemsByProjectId(projectId)).thenReturn(List.of(
                new ChecklistItem(item1, projectId, 1, "Setup IDE", null),
                new ChecklistItem(item2, projectId, 2, "Read Docs", null)
        ));
        when(checklistRepository.findCompletedItemIds(projectId, njId)).thenReturn(Set.of(item1));
        when(checklistRepository.findItemById(projectId, item2))
                .thenReturn(Optional.of(new ChecklistItem(item2, projectId, 2, "Read Docs", null)));
        when(checklistRepository.findItemById(projectId, item1))
                .thenReturn(Optional.of(new ChecklistItem(item1, projectId, 1, "Setup IDE", null)));

        List<ChecklistItemStatus> status = checklistService.getChecklist(njCaller, projectId);
        assertTrue(status.get(0).completed());
        assertFalse(status.get(1).completed());

        checklistService.markComplete(njCaller, projectId, item2);
        verify(checklistRepository).markComplete(any(UserProgress.class));

        checklistService.unmarkComplete(njCaller, projectId, item1);
        verify(checklistRepository).unmarkComplete(item1, njId);
    }

    @Test
    void nonAdminCannotAddChecklistItem() {
        when(memberRepository.findByProjectAndUser(projectId, njId))
                .thenReturn(Optional.of(new ProjectMember(projectId, njId, Role.NEW_JOINER, adminId, Instant.now())));

        assertThrows(AccessDeniedException.class,
                () -> checklistService.addItem(njCaller, projectId, 1, "Task", null));
    }

    @Test
    void adminAndKnowledgeOwnerCanViewTeamProgress() {
        UUID item1 = UUID.randomUUID();
        UUID item2 = UUID.randomUUID();
        when(memberRepository.findByProjectAndUser(projectId, adminId))
                .thenReturn(Optional.of(new ProjectMember(projectId, adminId, Role.ADMIN, adminId, Instant.now())));
        when(checklistRepository.findItemsByProjectId(projectId)).thenReturn(List.of(
                new ChecklistItem(item1, projectId, 1, "T1", null),
                new ChecklistItem(item2, projectId, 2, "T2", null)
        ));
        when(memberRepository.findByProjectId(projectId, new PageRequest(0, 100)))
                .thenReturn(new PageResult<>(List.of(
                        new ProjectMember(projectId, njId, Role.NEW_JOINER, adminId, Instant.now())), 0, 100, 1));
        when(userRepository.findById(njId))
                .thenReturn(Optional.of(new User(njId, "Joiner", "nj@test.com", "h", false, adminId, Instant.now())));
        when(checklistRepository.findCompletedItemIds(projectId, njId)).thenReturn(Set.of(item1));

        List<MemberProgress> progress = checklistService.getTeamProgress(adminCaller, projectId);

        assertEquals(1, progress.size());
        assertEquals(50, progress.get(0).completionPercentage());
        assertEquals(1, progress.get(0).completedCount());
        assertEquals(2, progress.get(0).totalCount());
    }
}
