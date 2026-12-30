package com.knowledgehub.exception;

/**
 * Thrown when a user with an initial password attempts an action before changing it (maps to HTTP 403).
 */
public class PasswordChangeRequiredException extends AccessDeniedException {

    public PasswordChangeRequiredException() {
        super("You must change your initial password before performing this action.");
    }
}
