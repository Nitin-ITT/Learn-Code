package com.knowledgehub.exception;

/**
 * Base runtime exception for all domain and application errors.
 */
public class KnowledgeHubException extends RuntimeException {

    public KnowledgeHubException(String message) {
        super(message);
    }

    public KnowledgeHubException(String message, Throwable cause) {
        super(message, cause);
    }
}
