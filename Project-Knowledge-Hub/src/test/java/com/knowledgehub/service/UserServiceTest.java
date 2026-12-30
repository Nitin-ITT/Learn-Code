package com.knowledgehub.service;

import com.knowledgehub.domain.Project;
import com.knowledgehub.domain.ProjectMember;
import com.knowledgehub.domain.Role;
import com.knowledgehub.domain.User;
import com.knowledgehub.domain.UserContext;
import com.knowledgehub.exception.AccessDeniedException;
import com.knowledgehub.exception.ConflictException;
import com.knowledgehub.repository.ProjectMemberRepository;
import com.knowledgehub.repository.ProjectRepository;
import com.knowledgehub.repository.TransactionManager;
import com.knowledgehub.repository.UserRepository;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private ProjectMemberRepository memberRepository;

    private UserService userService;
    private UUID projectId;
    private UUID adminId;
    private UUID koId;
    private UserContext adminCaller;
    private UserContext koCaller;

    @BeforeEach
    void setUp() {
        TransactionManager txManager = new TransactionManager(null) {
            @Override
            public <T> T inTransaction(Supplier<T> work) {
                return work.get();
            }
        };
        PasswordHasher hasher = new PasswordHasher();
        AuthService authService = new AuthService(userRepository, hasher, 8);
        AccessControl accessControl = new AccessControl(memberRepository);
        userService = new UserService(
                userRepository, projectRepository, memberRepository, txManager, accessControl, hasher, authService);

        projectId = UUID.randomUUID();
        adminId = UUID.randomUUID();
        koId = UUID.randomUUID();
        adminCaller = new UserContext(adminId, "Admin", "admin@test.com", false);
        koCaller = new UserContext(koId, "Owner", "ko@test.com", false);
    }

    @Test
    void adminCanAddNewKnowledgeOwner() {
        when(memberRepository.findByProjectAndUser(projectId, adminId))
                .thenReturn(Optional.of(new ProjectMember(projectId, adminId, Role.ADMIN, adminId, Instant.now())));
        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(new Project(projectId, "Hub", "", 90, Instant.now())));
        when(userRepository.findByEmail("priya@test.com")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(memberRepository.save(any(ProjectMember.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjectMember added = userService.addUserToProject(
                adminCaller, projectId, "Priya", "priya@test.com", Role.KNOWLEDGE_OWNER, "Temp1234");

        assertEquals(Role.KNOWLEDGE_OWNER, added.role());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void existingUserCanBeAssignedToAnotherProjectWithoutPassword() {
        UUID existingUserId = UUID.randomUUID();
        User existing = new User(existingUserId, "Priya", "priya@test.com", "hash", false, adminId, Instant.now());

        when(memberRepository.findByProjectAndUser(projectId, adminId))
                .thenReturn(Optional.of(new ProjectMember(projectId, adminId, Role.ADMIN, adminId, Instant.now())));
        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(new Project(projectId, "Hub", "", 90, Instant.now())));
        when(userRepository.findByEmail("priya@test.com")).thenReturn(Optional.of(existing));
        when(memberRepository.findByProjectAndUser(projectId, existingUserId)).thenReturn(Optional.empty());
        when(memberRepository.save(any(ProjectMember.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjectMember added = userService.addUserToProject(
                adminCaller, projectId, "Priya", "priya@test.com", Role.NEW_JOINER, null);

        assertEquals(existingUserId, added.userId());
        assertEquals(Role.NEW_JOINER, added.role());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void knowledgeOwnerCannotAddAnotherKnowledgeOwner() {
        when(memberRepository.findByProjectAndUser(projectId, koId))
                .thenReturn(Optional.of(
                        new ProjectMember(projectId, koId, Role.KNOWLEDGE_OWNER, adminId, Instant.now())));

        assertThrows(AccessDeniedException.class, () -> userService.addUserToProject(
                koCaller, projectId, "Bob", "bob@test.com", Role.KNOWLEDGE_OWNER, "Temp1234"));
    }

    @Test
    void addingDuplicateMemberThrowsConflict() {
        UUID existingUserId = UUID.randomUUID();
        User existing = new User(existingUserId, "Priya", "priya@test.com", "hash", false, adminId, Instant.now());

        when(memberRepository.findByProjectAndUser(projectId, adminId))
                .thenReturn(Optional.of(new ProjectMember(projectId, adminId, Role.ADMIN, adminId, Instant.now())));
        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(new Project(projectId, "Hub", "", 90, Instant.now())));
        when(userRepository.findByEmail("priya@test.com")).thenReturn(Optional.of(existing));
        when(memberRepository.findByProjectAndUser(projectId, existingUserId))
                .thenReturn(Optional.of(
                        new ProjectMember(projectId, existingUserId, Role.NEW_JOINER, adminId, Instant.now())));

        assertThrows(ConflictException.class, () -> userService.addUserToProject(
                adminCaller, projectId, "Priya", "priya@test.com", Role.NEW_JOINER, null));
    }
}
