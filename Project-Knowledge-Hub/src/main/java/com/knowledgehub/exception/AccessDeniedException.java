package com.knowledgehub.exception;

/**
 * Thrown when a user attempts an action outside their role or project membership (maps to HTTP 403).
 */
public class AccessDeniedException extends KnowledgeHubException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
