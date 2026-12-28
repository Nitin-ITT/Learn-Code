package com.knowledgehub.api.controller;

import com.knowledgehub.api.dto.AuthDtos.ChangePasswordRequest;
import com.knowledgehub.api.dto.AuthDtos.MessageResponse;
import com.knowledgehub.api.dto.AuthDtos.UpdateProfileRequest;
import com.knowledgehub.api.dto.AuthDtos.UserProfileResponse;
import com.knowledgehub.api.dto.AuthDtos.UserProjectSummary;
import com.knowledgehub.api.dto.AuthDtos.UserSummary;
import com.knowledgehub.api.security.CurrentUser;
import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.Project;
import com.knowledgehub.domain.Role;
import com.knowledgehub.domain.User;
import com.knowledgehub.domain.UserContext;
import com.knowledgehub.repository.ProjectMemberRepository;
import com.knowledgehub.repository.ProjectRepository;
import com.knowledgehub.service.AuthService;
import com.knowledgehub.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Endpoints for the currently authenticated user's profile and password.
 */
@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final AuthService authService;
    private final UserService userService;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository memberRepository;
    private final com.knowledgehub.repository.UserRepository userRepository;
    private final com.knowledgehub.service.AccessControl accessControl;

    public UserController(
            AuthService authService,
            UserService userService,
            ProjectRepository projectRepository,
            ProjectMemberRepository memberRepository,
            com.knowledgehub.repository.UserRepository userRepository,
            com.knowledgehub.service.AccessControl accessControl) {
        this.authService = authService;
        this.userService = userService;
        this.projectRepository = projectRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.accessControl = accessControl;
    }

    @GetMapping
    public List<UserSummary> listAllUsers() {
        accessControl.requireActivePassword(CurrentUser.get());
        return userRepository.findAll().stream()
                .map(u -> new UserSummary(u.id(), u.name(), u.email()))
                .toList();
    }

    @GetMapping("/me")
    public UserProfileResponse getProfile() {
        UserContext caller = CurrentUser.get();
        List<Project> projects = projectRepository
                .findByMemberUserId(caller.userId(), new PageRequest(0, 100))
                .items();

        List<UserProjectSummary> summaries = projects.stream()
                .map(project -> {
                    Role role = memberRepository.findByProjectAndUser(project.id(), caller.userId())
                            .map(m -> m.role())
                            .orElse(Role.NEW_JOINER);
                    return new UserProjectSummary(project.id(), project.name(), role);
                })
                .toList();

        return new UserProfileResponse(
                caller.userId(),
                caller.name(),
                caller.email(),
                caller.mustChangePassword(),
                summaries
        );
    }

    @PutMapping("/me")
    public UserProfileResponse updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        UserContext caller = CurrentUser.get();
        User updated = userService.updateOwnName(caller, request.name());
        return new UserProfileResponse(
                updated.id(),
                updated.name(),
                updated.email(),
                updated.mustChangePassword(),
                List.of()
        );
    }

    @PutMapping("/me/password")
    public MessageResponse changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        UserContext caller = CurrentUser.get();
        authService.changePassword(caller, request.currentPassword(), request.newPassword());
        return new MessageResponse("Password changed successfully");
    }
}
