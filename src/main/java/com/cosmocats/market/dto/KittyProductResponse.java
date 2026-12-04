package com.cosmocats.market.dto;

import java.math.BigDecimal;

public record KittyProductResponse(
        String name,
        BigDecimal price
) {
}
