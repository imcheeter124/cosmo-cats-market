package com.cosmocats.market.service.exception;

public class OrderAlreadyExistsException extends ResourceConflictException {

    public OrderAlreadyExistsException(Long cartId) {
        super("Order for cart " + cartId + " already exists");
    }
}
