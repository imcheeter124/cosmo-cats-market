package com.cosmocats.market.service.exception;

public class UnknownProductInOrderException extends InvalidReferenceException {

    public UnknownProductInOrderException(Long productId) {
        super("Product with id " + productId + " does not exist");
    }
}
