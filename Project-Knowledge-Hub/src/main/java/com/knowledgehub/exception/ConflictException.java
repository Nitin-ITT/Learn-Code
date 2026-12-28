package com.knowledgehub.exception;

/**
 * Thrown when an operation conflicts with existing state, such as a duplicate category name (maps to HTTP 409).
 */
public class ConflictException extends KnowledgeHubException {

    public ConflictException(String message) {
        super(message);
    }
}
