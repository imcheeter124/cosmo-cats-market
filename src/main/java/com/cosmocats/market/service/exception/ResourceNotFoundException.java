package com.cosmocats.market.service.exception;

/**
 * The requested resource does not exist. Mapped to 404.
 */
public abstract class ResourceNotFoundException extends RuntimeException {

    protected ResourceNotFoundException(String message) {
        super(message);
    }
}
