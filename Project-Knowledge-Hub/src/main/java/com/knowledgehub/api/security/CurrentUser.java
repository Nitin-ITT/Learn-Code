package com.knowledgehub.api.security;

import com.knowledgehub.domain.UserContext;
import com.knowledgehub.exception.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Extracts the authenticated {@link UserContext} from Spring Security's context.
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static UserContext get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserContext user)) {
            throw new AccessDeniedException("Authentication is required.");
        }
        return user;
    }
}
