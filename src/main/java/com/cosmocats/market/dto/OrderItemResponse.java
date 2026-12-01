package com.cosmocats.market.dto;

import java.math.BigDecimal;

public record OrderItemResponse(
        Long productId,
        int quantity,
        BigDecimal price
) {
}
