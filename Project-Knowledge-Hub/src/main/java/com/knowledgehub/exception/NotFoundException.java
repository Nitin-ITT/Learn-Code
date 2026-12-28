package com.knowledgehub.exception;

/**
 * Thrown when a requested entity does not exist or is outside the active project (maps to HTTP 404).
 */
public class NotFoundException extends KnowledgeHubException {

    public NotFoundException(String message) {
        super(message);
    }
}
