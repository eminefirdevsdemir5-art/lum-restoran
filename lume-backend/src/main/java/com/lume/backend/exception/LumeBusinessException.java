package com.lume.backend.exception;

import org.springframework.http.HttpStatus;

/**
 * İş kuralları ihlallerinde kullanılan özel uygulama istisnası.
 */
public class LumeBusinessException extends RuntimeException {
    private final HttpStatus status;

    public LumeBusinessException(String message) {
        this(message, HttpStatus.BAD_REQUEST);
    }

    public LumeBusinessException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
