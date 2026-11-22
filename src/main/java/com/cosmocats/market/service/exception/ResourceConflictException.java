package com.cosmocats.market.service.exception;

/**
 * The request is valid but clashes with data that already exists. Mapped to 409.
 */
public abstract class ResourceConflictException extends RuntimeException {

    protected ResourceConflictException(String message) {
        super(message);
    }
}
