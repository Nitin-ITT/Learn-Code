package com.knowledgehub.exception;

/**
 * Thrown when input data fails validation rules (maps to HTTP 400).
 */
public class ValidationException extends KnowledgeHubException {

    public ValidationException(String message) {
        super(message);
    }
}
