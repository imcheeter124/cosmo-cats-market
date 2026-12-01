package com.cosmocats.market.service.exception;

public class OrderNotFoundException extends ResourceNotFoundException {

    private OrderNotFoundException(String message) {
        super(message);
    }

    public static OrderNotFoundException byId(Long id) {
        return new OrderNotFoundException("Order with id " + id + " not found");
    }

    public static OrderNotFoundException byCartId(Long cartId) {
        return new OrderNotFoundException("Order for cart " + cartId + " not found");
    }
}
