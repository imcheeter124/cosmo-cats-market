package com.cosmocats.market.domain;

import com.cosmocats.market.common.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Singular;
import lombok.Value;

@Value
@Builder(toBuilder = true)
public class Order {
    Long id;
    Long cartId;
    String customerId;
    @Singular
    List<OrderItem> items;
    OrderStatus status;
    Instant createdAt;

    public BigDecimal getTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (OrderItem item : items) {
            total = total.add(item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
        }
        return total;
    }
}
