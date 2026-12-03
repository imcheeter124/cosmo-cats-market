package com.cosmocats.market.service.impl;

import com.cosmocats.market.common.OrderStatus;
import com.cosmocats.market.domain.Order;
import com.cosmocats.market.domain.OrderItem;
import com.cosmocats.market.domain.ProductSales;
import com.cosmocats.market.repository.OrderRepository;
import com.cosmocats.market.repository.ProductRepository;
import com.cosmocats.market.repository.entity.OrderEntity;
import com.cosmocats.market.repository.entity.OrderItemEntity;
import com.cosmocats.market.repository.entity.ProductEntity;
import com.cosmocats.market.service.OrderService;
import com.cosmocats.market.service.exception.OrderAlreadyExistsException;
import com.cosmocats.market.service.exception.OrderNotFoundException;
import com.cosmocats.market.service.exception.UnknownProductInOrderException;
import com.cosmocats.market.service.mapper.EntityMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final EntityMapper entityMapper;
    private final Clock clock;

    @Override
    @Transactional
    public Order placeOrder(Order order) {
        if (orderRepository.findByNaturalId(order.getCartId()).isPresent()) {
            throw new OrderAlreadyExistsException(order.getCartId());
        }

        OrderEntity entity = new OrderEntity();
        entity.setCartId(order.getCartId());
        entity.setCustomerId(order.getCustomerId());
        entity.setStatus(OrderStatus.CREATED);
        // PostgreSQL keeps microseconds; truncating here makes the response equal to what is stored
        entity.setCreatedAt(Instant.now(clock).truncatedTo(ChronoUnit.MICROS));
        for (OrderItem item : order.getItems()) {
            ProductEntity product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new UnknownProductInOrderException(item.getProductId()));

            OrderItemEntity itemEntity = new OrderItemEntity();
            itemEntity.setProduct(product);
            itemEntity.setQuantity(item.getQuantity());
            itemEntity.setPrice(product.getPrice());
            entity.addItem(itemEntity);
        }

        OrderEntity saved = orderRepository.save(entity);
        log.info("Placed order id={} cartId={} items={}", saved.getId(), saved.getCartId(), saved.getItems().size());
        return entityMapper.toDomain(saved);
    }

    @Override
    public Order getById(Long id) {
        return orderRepository.findById(id)
                .map(entityMapper::toDomain)
                .orElseThrow(() -> OrderNotFoundException.byId(id));
    }

    @Override
    public Order getByCartId(Long cartId) {
        return orderRepository.findByNaturalId(cartId)
                .map(entityMapper::toDomain)
                .orElseThrow(() -> OrderNotFoundException.byCartId(cartId));
    }

    @Override
    public List<ProductSales> getBestSellingProducts(int limit) {
        return orderRepository.findBestSellingProducts(OrderStatus.CANCELLED, PageRequest.of(0, limit))
                .stream()
                .map(entityMapper::toDomain)
                .toList();
    }
}
