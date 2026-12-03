package com.cosmocats.market.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.cosmocats.market.common.OrderStatus;
import com.cosmocats.market.domain.Order;
import com.cosmocats.market.domain.OrderItem;
import com.cosmocats.market.domain.ProductSales;
import com.cosmocats.market.repository.OrderRepository;
import com.cosmocats.market.repository.ProductRepository;
import com.cosmocats.market.repository.entity.CategoryEntity;
import com.cosmocats.market.repository.entity.OrderEntity;
import com.cosmocats.market.repository.entity.ProductEntity;
import com.cosmocats.market.repository.projection.ProductSalesProjection;
import com.cosmocats.market.service.exception.OrderAlreadyExistsException;
import com.cosmocats.market.service.exception.OrderNotFoundException;
import com.cosmocats.market.service.exception.UnknownProductInOrderException;
import com.cosmocats.market.service.mapper.EntityMapper;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderServiceImpl")
class OrderServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-11-20T10:15:30.123456789Z");

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;

    private OrderServiceImpl orderService;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        orderService = new OrderServiceImpl(orderRepository, productRepository, new EntityMapper(), clock);
    }

    @Test
    void shouldPlaceOrderWithCurrentPricesAndCreatedStatus() {
        when(orderRepository.findByNaturalId(7L)).thenReturn(Optional.empty());
        when(productRepository.findById(52L)).thenReturn(Optional.of(product(52L, "12.50")));
        when(orderRepository.save(any(OrderEntity.class))).thenAnswer(invocation -> {
            OrderEntity entity = invocation.getArgument(0);
            entity.setId(1L);
            return entity;
        });

        Order placed = orderService.placeOrder(order(7L, 52L, 3));

        assertThat(placed.getId()).isEqualTo(1L);
        assertThat(placed.getCustomerId()).isEqualTo("space-cat");
        assertThat(placed.getStatus()).isEqualTo(OrderStatus.CREATED);
        assertThat(placed.getItems()).singleElement()
                .satisfies(item -> assertThat(item.getPrice()).isEqualByComparingTo("12.50"));
        assertThat(placed.getTotal()).isEqualByComparingTo("37.50");
    }

    @Test
    void shouldStoreCreationTimeInDatabasePrecision() {
        when(orderRepository.findByNaturalId(7L)).thenReturn(Optional.empty());
        when(productRepository.findById(52L)).thenReturn(Optional.of(product(52L, "12.50")));
        when(orderRepository.save(any(OrderEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Order placed = orderService.placeOrder(order(7L, 52L, 1));

        assertThat(placed.getCreatedAt()).isEqualTo(Instant.parse("2026-11-20T10:15:30.123456Z"));
    }

    @Test
    void shouldRejectSecondOrderForSameCart() {
        when(orderRepository.findByNaturalId(7L)).thenReturn(Optional.of(new OrderEntity()));

        assertThatThrownBy(() -> orderService.placeOrder(order(7L, 52L, 1)))
                .isInstanceOf(OrderAlreadyExistsException.class)
                .hasMessage("Order for cart 7 already exists");
        verify(orderRepository, never()).save(any());
    }

    @Test
    void shouldRejectOrderWithUnknownProduct() {
        when(orderRepository.findByNaturalId(7L)).thenReturn(Optional.empty());
        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.placeOrder(order(7L, 999L, 1)))
                .isInstanceOf(UnknownProductInOrderException.class)
                .hasMessage("Product with id 999 does not exist");
        verify(orderRepository, never()).save(any());
    }

    @Test
    void shouldThrowWhenOrderIsMissing() {
        when(orderRepository.findById(42L)).thenReturn(Optional.empty());
        when(orderRepository.findByNaturalId(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.getById(42L))
                .isInstanceOf(OrderNotFoundException.class)
                .hasMessage("Order with id 42 not found");
        assertThatThrownBy(() -> orderService.getByCartId(42L))
                .isInstanceOf(OrderNotFoundException.class)
                .hasMessage("Order for cart 42 not found");
    }

    @Test
    void shouldExcludeCancelledOrdersFromReport() {
        ProductSalesProjection row = new ProductSalesProjection() {
            @Override
            public Long getProductId() {
                return 52L;
            }

            @Override
            public String getProductName() {
                return "Star Milk";
            }

            @Override
            public Long getTotalQuantity() {
                return 7L;
            }
        };
        when(orderRepository.findBestSellingProducts(eq(OrderStatus.CANCELLED), eq(PageRequest.of(0, 5))))
                .thenReturn(List.of(row));

        List<ProductSales> report = orderService.getBestSellingProducts(5);

        assertThat(report).singleElement()
                .satisfies(sales -> {
                    assertThat(sales.getProductName()).isEqualTo("Star Milk");
                    assertThat(sales.getTotalQuantity()).isEqualTo(7L);
                });
    }

    private static Order order(Long cartId, Long productId, int quantity) {
        return Order.builder()
                .cartId(cartId)
                .customerId("space-cat")
                .item(OrderItem.builder().productId(productId).quantity(quantity).build())
                .build();
    }

    private static ProductEntity product(Long id, String price) {
        CategoryEntity category = new CategoryEntity();
        category.setId(1L);
        ProductEntity product = new ProductEntity();
        product.setId(id);
        product.setName("Star Milk");
        product.setPrice(new BigDecimal(price));
        product.setCategory(category);
        return product;
    }
}
