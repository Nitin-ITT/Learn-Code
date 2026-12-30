package com.knowledgehub.api.controller;

import com.knowledgehub.api.dto.AuthDtos.MessageResponse;
import com.knowledgehub.api.dto.ProjectDtos.AddMemberRequest;
import com.knowledgehub.api.dto.ProjectDtos.AddMemberResponse;
import com.knowledgehub.api.dto.ProjectDtos.ChangeRoleRequest;
import com.knowledgehub.api.dto.ProjectDtos.CreateProjectRequest;
import com.knowledgehub.api.dto.ProjectDtos.MemberResponse;
import com.knowledgehub.api.dto.ProjectDtos.UpdateProjectRequest;
import com.knowledgehub.api.security.CurrentUser;
import com.knowledgehub.domain.PageRequest;
import com.knowledgehub.domain.PageResult;
import com.knowledgehub.domain.Project;
import com.knowledgehub.domain.ProjectMember;
import com.knowledgehub.domain.User;
import com.knowledgehub.domain.UserContext;
import com.knowledgehub.repository.UserRepository;
import com.knowledgehub.service.ProjectService;
import com.knowledgehub.service.UserService;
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
 * REST endpoints for projects and project memberships.
 */
@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {

    private final ProjectService projectService;
    private final UserService userService;
    private final UserRepository userRepository;

    public ProjectController(
            ProjectService projectService,
            UserService userService,
            UserRepository userRepository) {
        this.projectService = projectService;
        this.userService = userService;
        this.userRepository = userRepository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Project createProject(@Valid @RequestBody CreateProjectRequest request) {
        return projectService.createProject(
                CurrentUser.get(),
                request.name(),
                request.description(),
                request.reviewIntervalDays()
        );
    }

    @GetMapping
    public PageResult<Project> listProjects(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return projectService.listMyProjects(CurrentUser.get(), new PageRequest(page, size));
    }

    @GetMapping("/{projectId}")
    public Project getProject(@PathVariable UUID projectId) {
        return projectService.getProject(CurrentUser.get(), projectId);
    }

    @PutMapping("/{projectId}")
    public Project updateProject(
            @PathVariable UUID projectId,
            @Valid @RequestBody UpdateProjectRequest request) {
        return projectService.updateProject(
                CurrentUser.get(),
                projectId,
                request.name(),
                request.description(),
                request.reviewIntervalDays()
        );
    }

    @DeleteMapping("/{projectId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProject(@PathVariable UUID projectId) {
        projectService.deleteProject(CurrentUser.get(), projectId);
    }

    @GetMapping("/{projectId}/members")
    public PageResult<MemberResponse> listMembers(
            @PathVariable UUID projectId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResult<ProjectMember> members = projectService.listMembers(
                CurrentUser.get(), projectId, new PageRequest(page, size));
        List<MemberResponse> items = members.items().stream()
                .map(m -> {
                    User user = userRepository.findById(m.userId()).orElse(null);
                    return new MemberResponse(
                            m.userId(),
                            user != null ? user.name() : "(unknown)",
                            user != null ? user.email() : "",
                            m.role(),
                            m.createdAt()
                    );
                })
                .toList();
        return new PageResult<>(items, members.page(), members.size(), members.totalElements());
    }

    @PostMapping("/{projectId}/members")
    @ResponseStatus(HttpStatus.CREATED)
    public AddMemberResponse addMember(
            @PathVariable UUID projectId,
            @Valid @RequestBody AddMemberRequest request) {
        UserContext caller = CurrentUser.get();
        ProjectMember member = userService.addUserToProject(
                caller,
                projectId,
                request.name(),
                request.email(),
                request.role(),
                request.initialPassword()
        );
        boolean mustChange = userRepository.findById(member.userId())
                .map(User::mustChangePassword)
                .orElse(true);
        return new AddMemberResponse("Member added successfully", member.userId(), member.role(), mustChange);
    }

    @PutMapping("/{projectId}/members/{userId}")
    public MessageResponse changeMemberRole(
            @PathVariable UUID projectId,
            @PathVariable UUID userId,
            @Valid @RequestBody ChangeRoleRequest request) {
        projectService.changeMemberRole(CurrentUser.get(), projectId, userId, request.role());
        return new MessageResponse("Member role updated");
    }

    @DeleteMapping("/{projectId}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(
            @PathVariable UUID projectId,
            @PathVariable UUID userId) {
        projectService.removeMember(CurrentUser.get(), projectId, userId);
    }
}
