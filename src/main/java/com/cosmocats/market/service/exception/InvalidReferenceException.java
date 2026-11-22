package com.cosmocats.market.service.exception;

/**
 * The request body points to something that does not exist (a category, a product). Mapped to 400.
 */
public abstract class InvalidReferenceException extends RuntimeException {

    protected InvalidReferenceException(String message) {
        super(message);
    }
}
