package com.knowledgehub.service;

import com.knowledgehub.domain.ProjectMember;
import com.knowledgehub.domain.Role;
import com.knowledgehub.domain.User;
import com.knowledgehub.domain.UserContext;
import com.knowledgehub.exception.AccessDeniedException;
import com.knowledgehub.exception.ConflictException;
import com.knowledgehub.exception.NotFoundException;
import com.knowledgehub.exception.ValidationException;
import com.knowledgehub.repository.ProjectMemberRepository;
import com.knowledgehub.repository.ProjectRepository;
import com.knowledgehub.repository.TransactionManager;
import com.knowledgehub.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Manages user onboarding into projects and profile updates.
 */
public class UserService {

    private static final Logger LOG = LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository memberRepository;
    private final TransactionManager txManager;
    private final AccessControl accessControl;
    private final PasswordHasher passwordHasher;
    private final AuthService authService;

    public UserService(
            UserRepository userRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository memberRepository,
            TransactionManager txManager,
            AccessControl accessControl,
            PasswordHasher passwordHasher,
            AuthService authService) {
        this.userRepository = userRepository;
        this.projectRepository = projectRepository;
        this.memberRepository = memberRepository;
        this.txManager = txManager;
        this.accessControl = accessControl;
        this.passwordHasher = passwordHasher;
        this.authService = authService;
    }

    /**
     * Adds a new or existing user to a project.
     * Administrators may add {@code KNOWLEDGE_OWNER} or {@code NEW_JOINER};
     * Knowledge Owners may add {@code NEW_JOINER} only.
     *
     * @param caller          authenticated caller
     * @param projectId       target project
     * @param name            new user's name (required if creating a new account)
     * @param email           user's email
     * @param role            assigned role in the project
     * @param initialPassword initial password (required only if creating a new account)
     * @return created project membership
     */
    public ProjectMember addUserToProject(
            UserContext caller,
            UUID projectId,
            String name,
            String email,
            Role role,
            String initialPassword) {
        ProjectMember callerMember = accessControl.requireRole(caller, projectId, Role.ADMIN, Role.KNOWLEDGE_OWNER);
        validateRoleAssignmentPermission(callerMember.role(), role);

        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new ValidationException("A valid email address is required.");
        }
        String normalizedEmail = email.trim().toLowerCase();

        projectRepository.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Project not found."));

        return txManager.inTransaction(() -> {
            Optional<User> existing = userRepository.findByEmail(normalizedEmail);
            User targetUser;
            if (existing.isPresent()) {
                targetUser = existing.get();
                if (memberRepository.findByProjectAndUser(projectId, targetUser.id()).isPresent()) {
                    throw new ConflictException("User is already a member of this project.");
                }
            } else {
                if (name == null || name.isBlank()) {
                    throw new ValidationException("Name is required when creating a new user.");
                }
                authService.validateNewPassword(null, initialPassword);
                targetUser = userRepository.save(new User(
                        UUID.randomUUID(),
                        name.trim(),
                        normalizedEmail,
                        passwordHasher.hash(initialPassword),
                        true,
                        caller.userId(),
                        Instant.now()
                ));
            }

            ProjectMember member = memberRepository.save(new ProjectMember(
                    projectId,
                    targetUser.id(),
                    role,
                    caller.userId(),
                    Instant.now()
            ));
            LOG.info("Added userId={} to projectId={} with role={} by caller={}",
                    targetUser.id(), projectId, role, caller.userId());
            return member;
        });
    }

    public User updateOwnName(UserContext caller, String newName) {
        accessControl.requireActivePassword(caller);
        if (newName == null || newName.isBlank()) {
            throw new ValidationException("Name cannot be empty.");
        }
        userRepository.updateName(caller.userId(), newName.trim());
        return userRepository.findById(caller.userId())
                .orElseThrow(() -> new NotFoundException("User not found."));
    }

    private void validateRoleAssignmentPermission(Role callerRole, Role targetRole) {
        if (targetRole == null) {
            throw new ValidationException("Role is required.");
        }
        if (targetRole == Role.ADMIN) {
            throw new AccessDeniedException("Administrators cannot be added through member onboarding.");
        }
        if (callerRole == Role.KNOWLEDGE_OWNER && targetRole != Role.NEW_JOINER) {
            throw new AccessDeniedException("Knowledge Owners can only add New Joiners.");
        }
    }
}
