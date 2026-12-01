package com.cosmocats.market.web;

import com.cosmocats.market.domain.Order;
import com.cosmocats.market.dto.OrderRequest;
import com.cosmocats.market.dto.OrderResponse;
import com.cosmocats.market.service.OrderService;
import com.cosmocats.market.web.mapper.OrderMapper;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final OrderMapper orderMapper;

    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(@Valid @RequestBody OrderRequest request,
                                                    Authentication authentication) {
        // The owner always comes from the token, never from the request body
        Order placed = orderService.placeOrder(orderMapper.toDomain(request, authentication.getName()));
        URI location = URI.create("/api/v1/orders/" + placed.getId());
        return ResponseEntity.created(location).body(orderMapper.toResponse(placed));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(orderMapper.toResponse(orderService.getById(id)));
    }

    @GetMapping("/by-cart/{cartId}")
    public ResponseEntity<OrderResponse> getByCartId(@PathVariable Long cartId) {
        return ResponseEntity.ok(orderMapper.toResponse(orderService.getByCartId(cartId)));
    }
}
