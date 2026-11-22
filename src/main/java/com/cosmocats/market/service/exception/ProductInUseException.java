package com.cosmocats.market.service.exception;

public class ProductInUseException extends ResourceConflictException {

    public ProductInUseException(Long productId) {
        super("Product with id " + productId + " is part of existing orders and can't be deleted");
    }
}
