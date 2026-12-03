package com.cosmocats.market.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id,
        Long cartId,
        String customerId,
        String status,
        Instant createdAt,
        List<OrderItemResponse> items,
        BigDecimal total
) {
}
