package com.knowledgehub.console;

/**
 * Represents an HTTP error returned by the Project Knowledge Hub REST API.
 */
public class ApiClientException extends RuntimeException {

    private final int status;
    private final String errorCode;

    public ApiClientException(int status, String errorCode, String message) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    public int getStatus() {
        return status;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
