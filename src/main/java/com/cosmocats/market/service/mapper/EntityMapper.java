package com.cosmocats.market.service.mapper;

import com.cosmocats.market.domain.Category;
import com.cosmocats.market.domain.Order;
import com.cosmocats.market.domain.OrderItem;
import com.cosmocats.market.domain.Product;
import com.cosmocats.market.domain.ProductSales;
import com.cosmocats.market.repository.entity.CategoryEntity;
import com.cosmocats.market.repository.entity.OrderEntity;
import com.cosmocats.market.repository.entity.OrderItemEntity;
import com.cosmocats.market.repository.entity.ProductEntity;
import com.cosmocats.market.repository.projection.ProductSalesProjection;
import org.springframework.stereotype.Component;

/**
 * Maps between JPA entities (database layer) and domain objects (business layer).
 */
@Component
public class EntityMapper {

    public Product toDomain(ProductEntity entity) {
        return Product.builder()
                .id(entity.getId())
                .name(entity.getName())
                .description(entity.getDescription())
                .price(entity.getPrice())
                .categoryId(entity.getCategory().getId())
                .build();
    }

    public ProductEntity toEntity(Product product, CategoryEntity category) {
        ProductEntity entity = new ProductEntity();
        copyToEntity(product, category, entity);
        return entity;
    }

    public void copyToEntity(Product product, CategoryEntity category, ProductEntity entity) {
        entity.setName(product.getName());
        entity.setDescription(product.getDescription());
        entity.setPrice(product.getPrice());
        entity.setCategory(category);
    }

    public Category toDomain(CategoryEntity entity) {
        return Category.builder()
                .id(entity.getId())
                .name(entity.getName())
                .build();
    }

    public Order toDomain(OrderEntity entity) {
        Order.OrderBuilder order = Order.builder()
                .id(entity.getId())
                .cartId(entity.getCartId())
                .customerId(entity.getCustomerId())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt());
        for (OrderItemEntity item : entity.getItems()) {
            order.item(OrderItem.builder()
                    .productId(item.getProduct().getId())
                    .quantity(item.getQuantity())
                    .price(item.getPrice())
                    .build());
        }
        return order.build();
    }

    public ProductSales toDomain(ProductSalesProjection projection) {
        return ProductSales.builder()
                .productId(projection.getProductId())
                .productName(projection.getProductName())
                .totalQuantity(projection.getTotalQuantity())
                .build();
    }
}
