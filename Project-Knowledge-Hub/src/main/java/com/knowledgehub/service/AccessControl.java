package com.knowledgehub.service;

import com.knowledgehub.domain.ProjectMember;
import com.knowledgehub.domain.Role;
import com.knowledgehub.domain.UserContext;
import com.knowledgehub.exception.AccessDeniedException;
import com.knowledgehub.exception.PasswordChangeRequiredException;
import com.knowledgehub.repository.ProjectMemberRepository;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

/**
 * Centralized authorization and password-change enforcement for all service methods.
 */
public class AccessControl {

    private final ProjectMemberRepository memberRepository;

    public AccessControl(ProjectMemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    public void requireActivePassword(UserContext caller) {
        if (caller == null) {
            throw new AccessDeniedException("Authentication is required.");
        }
        if (caller.mustChangePassword()) {
            throw new PasswordChangeRequiredException();
        }
    }

    public ProjectMember requireMember(UserContext caller, UUID projectId) {
        requireActivePassword(caller);
        return memberRepository.findByProjectAndUser(projectId, caller.userId())
                .orElseThrow(() -> new AccessDeniedException("You are not a member of this project."));
    }

    public ProjectMember requireRole(UserContext caller, UUID projectId, Role... allowedRoles) {
        ProjectMember member = requireMember(caller, projectId);
        Set<Role> allowed = EnumSet.noneOf(Role.class);
        for (Role role : allowedRoles) {
            allowed.add(role);
        }
        if (!allowed.contains(member.role())) {
            throw new AccessDeniedException("Your role in this project does not allow this action.");
        }
        return member;
    }
}
