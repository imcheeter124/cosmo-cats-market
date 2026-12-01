package com.cosmocats.market.web.mapper;

import com.cosmocats.market.domain.Order;
import com.cosmocats.market.domain.OrderItem;
import com.cosmocats.market.dto.OrderItemRequest;
import com.cosmocats.market.dto.OrderItemResponse;
import com.cosmocats.market.dto.OrderRequest;
import com.cosmocats.market.dto.OrderResponse;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class OrderMapper {

    public Order toDomain(OrderRequest request, String customerId) {
        Order.OrderBuilder order = Order.builder()
                .cartId(request.cartId())
                .customerId(customerId);
        for (OrderItemRequest item : request.items()) {
            order.item(OrderItem.builder()
                    .productId(item.productId())
                    .quantity(item.quantity())
                    .build());
        }
        return order.build();
    }

    public OrderResponse toResponse(Order order) {
        List<OrderItemResponse> items = new ArrayList<>();
        for (OrderItem item : order.getItems()) {
            items.add(new OrderItemResponse(item.getProductId(), item.getQuantity(), item.getPrice()));
        }
        return new OrderResponse(
                order.getId(),
                order.getCartId(),
                order.getCustomerId(),
                order.getStatus().name(),
                order.getCreatedAt(),
                items,
                order.getTotal()
        );
    }
}
