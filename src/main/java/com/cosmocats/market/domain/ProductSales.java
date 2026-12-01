package com.cosmocats.market.domain;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ProductSales {
    Long productId;
    String productName;
    long totalQuantity;
}
