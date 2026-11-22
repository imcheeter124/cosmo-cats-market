package com.cosmocats.market.service.exception;

public class ProductAlreadyExistsException extends ResourceConflictException {

    public ProductAlreadyExistsException(String name, Long categoryId) {
        super("Product \"" + name + "\" already exists in category " + categoryId);
    }
}
