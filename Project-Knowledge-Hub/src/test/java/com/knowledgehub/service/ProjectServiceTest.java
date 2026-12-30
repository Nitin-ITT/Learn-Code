package com.knowledgehub.service;

import com.knowledgehub.domain.Project;
import com.knowledgehub.domain.ProjectMember;
import com.knowledgehub.domain.Role;
import com.knowledgehub.domain.UserContext;
import com.knowledgehub.exception.ConflictException;
import com.knowledgehub.exception.PasswordChangeRequiredException;
import com.knowledgehub.repository.ProjectMemberRepository;
import com.knowledgehub.repository.ProjectRepository;
import com.knowledgehub.repository.TransactionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private ProjectMemberRepository memberRepository;

    private ProjectService projectService;
    private UUID adminId;
    private UserContext adminCaller;

    @BeforeEach
    void setUp() {
        TransactionManager txManager = new TransactionManager(null) {
            @Override
            public <T> T inTransaction(Supplier<T> work) {
                return work.get();
            }
        };
        projectService = new ProjectService(
                projectRepository, memberRepository, txManager, new AccessControl(memberRepository), 90);
        adminId = UUID.randomUUID();
        adminCaller = new UserContext(adminId, "Admin", "admin@test.com", false);
    }

    @Test
    void createProjectAssignsCreatorAsAdminWithDefaultInterval() {
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));
        when(memberRepository.save(any(ProjectMember.class))).thenAnswer(inv -> inv.getArgument(0));

        Project created = projectService.createProject(adminCaller, "Payments", "Core docs", null);

        assertEquals("Payments", created.name());
        assertEquals(90, created.reviewIntervalDays());
        verify(memberRepository).save(any(ProjectMember.class));
    }

    @Test
    void userWhoMustChangePasswordCannotCreateProject() {
        UserContext unactivated = new UserContext(adminId, "Admin", "admin@test.com", true);
        assertThrows(PasswordChangeRequiredException.class,
                () -> projectService.createProject(unactivated, "Payments", "Core docs", null));
    }

    @Test
    void cannotDemoteLastAdmin() {
        UUID projectId = UUID.randomUUID();
        ProjectMember adminMember = new ProjectMember(projectId, adminId, Role.ADMIN, adminId, Instant.now());
        when(memberRepository.findByProjectAndUser(projectId, adminId)).thenReturn(Optional.of(adminMember));
        when(memberRepository.countAdmins(projectId)).thenReturn(1L);

        assertThrows(ConflictException.class,
                () -> projectService.changeMemberRole(adminCaller, projectId, adminId, Role.NEW_JOINER));
    }
}
