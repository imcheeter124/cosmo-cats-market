package com.cosmocats.market.dto;

public record ProductSalesResponse(
        Long productId,
        String productName,
        long totalQuantity
) {
}
