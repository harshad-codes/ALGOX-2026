package com.algox.scholarship.exception;

import org.springframework.http.HttpStatus;

/**
 * Runtime exception carrying an explicit HTTP status code for API error responses.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
