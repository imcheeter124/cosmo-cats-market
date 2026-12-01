package com.cosmocats.market.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cosmocats.market.AbstractIT;
import com.cosmocats.market.common.OrderStatus;
import com.cosmocats.market.repository.entity.CategoryEntity;
import com.cosmocats.market.repository.entity.OrderEntity;
import com.cosmocats.market.repository.entity.OrderItemEntity;
import com.cosmocats.market.repository.entity.ProductEntity;
import com.cosmocats.market.repository.projection.ProductSalesProjection;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Checks the database itself: Liquibase migrations, constraints and custom queries.
 * Constraints are tested directly through repositories, without the service checks in front of them.
 */
@DisplayName("Repositories and database schema")
class RepositoryIT extends AbstractIT {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldApplyAllMigrationsExceptDevSampleData() {
        Integer applied = jdbcTemplate.queryForObject("select count(*) from databasechangelog", Integer.class);
        Integer sampleData = jdbcTemplate.queryForObject(
                "select count(*) from databasechangelog where id = '004-insert-sample-products'", Integer.class);

        assertThat(applied).isEqualTo(8);
        assertThat(sampleData).isZero();
        assertThat(categoryRepository.count()).isEqualTo(3);
    }

    @Test
    void shouldCreateIndexOnProductName() {
        Integer indexes = jdbcTemplate.queryForObject(
                "select count(*) from pg_indexes where tablename = 'product' and indexname = 'idx_product_name'",
                Integer.class);

        assertThat(indexes).isEqualTo(1);
    }

    @Test
    void shouldGenerateCategoryIdsThatDoNotClashWithReferenceData() {
        CategoryEntity category = new CategoryEntity();
        category.setName("Moon cheese");

        CategoryEntity saved = categoryRepository.saveAndFlush(category);

        assertThat(saved.getId()).isGreaterThan(3L);
        categoryRepository.delete(saved);
    }

    @Test
    void shouldRejectDuplicateCategoryName() {
        CategoryEntity duplicate = new CategoryEntity();
        duplicate.setName("Cosmic dairy");

        assertThatThrownBy(() -> categoryRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectDuplicateProductNameInSameCategoryOnDatabaseLevel() {
        saveProduct("Star Milk", "12.50", 1);

        assertThatThrownBy(() -> productRepository.saveAndFlush(newProduct("Star Milk", "1.00", 1)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldAllowSameProductNameInDifferentCategories() {
        saveProduct("Star Milk", "12.50", 1);

        productRepository.saveAndFlush(newProduct("Star Milk", "1.00", 2));

        assertThat(productRepository.count()).isEqualTo(2);
    }

    @Test
    void shouldRejectNonPositivePriceOnDatabaseLevel() {
        assertThatThrownBy(() -> productRepository.saveAndFlush(newProduct("Free Milk", "0.00", 1)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldFindOrderByNaturalId() {
        ProductEntity product = saveProduct("Star Milk", "12.50", 1);
        orderRepository.saveAndFlush(newOrder(42L, OrderStatus.CREATED, product, 2));

        assertThat(orderRepository.findByNaturalId(42L)).get()
                .extracting(OrderEntity::getCartId)
                .isEqualTo(42L);
        assertThat(orderRepository.findByNaturalId(43L)).isEmpty();
    }

    @Test
    void shouldRejectSecondOrderForSameCartOnDatabaseLevel() {
        ProductEntity product = saveProduct("Star Milk", "12.50", 1);
        orderRepository.saveAndFlush(newOrder(42L, OrderStatus.CREATED, product, 1));

        assertThatThrownBy(() -> orderRepository.saveAndFlush(newOrder(42L, OrderStatus.CREATED, product, 1)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectNonPositiveQuantityOnDatabaseLevel() {
        ProductEntity product = saveProduct("Star Milk", "12.50", 1);

        assertThatThrownBy(() -> orderRepository.saveAndFlush(newOrder(42L, OrderStatus.CREATED, product, 0)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldDeleteOrderItemsTogetherWithOrder() {
        ProductEntity product = saveProduct("Star Milk", "12.50", 1);
        OrderEntity order = orderRepository.saveAndFlush(newOrder(42L, OrderStatus.CREATED, product, 2));

        orderRepository.deleteById(order.getId());

        Integer items = jdbcTemplate.queryForObject("select count(*) from order_item", Integer.class);
        assertThat(items).isZero();
        assertThat(productRepository.existsById(product.getId())).isTrue();
    }

    @Test
    void shouldReportBestSellersSortedByQuantityAndName() {
        ProductEntity milk = saveProduct("Star Milk", "12.50", 1);
        ProductEntity yarn = saveProduct("Comet Yarn Ball", "7.00", 2);
        ProductEntity treats = saveProduct("Asteroid Treats", "3.00", 3);
        orderRepository.saveAndFlush(newOrder(1L, OrderStatus.PAID, milk, 5));
        orderRepository.saveAndFlush(newOrder(2L, OrderStatus.CREATED, yarn, 2));
        orderRepository.saveAndFlush(newOrder(3L, OrderStatus.CREATED, treats, 2));
        orderRepository.saveAndFlush(newOrder(4L, OrderStatus.CANCELLED, yarn, 100));

        List<ProductSalesProjection> report =
                orderRepository.findBestSellingProducts(OrderStatus.CANCELLED, PageRequest.of(0, 10));

        assertThat(report).extracting(ProductSalesProjection::getProductName)
                .containsExactly("Star Milk", "Asteroid Treats", "Comet Yarn Ball");
        assertThat(report).extracting(ProductSalesProjection::getTotalQuantity)
                .containsExactly(5L, 2L, 2L);
    }

    @Test
    void shouldKnowWhetherProductIsUsedInOrders() {
        ProductEntity milk = saveProduct("Star Milk", "12.50", 1);
        ProductEntity yarn = saveProduct("Comet Yarn Ball", "7.00", 2);
        orderRepository.saveAndFlush(newOrder(1L, OrderStatus.CREATED, milk, 1));

        assertThat(orderRepository.existsByItems_Product_Id(milk.getId())).isTrue();
        assertThat(orderRepository.existsByItems_Product_Id(yarn.getId())).isFalse();
    }

    private ProductEntity newProduct(String name, String price, long categoryId) {
        ProductEntity product = new ProductEntity();
        product.setName(name);
        product.setPrice(new BigDecimal(price));
        product.setCategory(categoryRepository.getReferenceById(categoryId));
        return product;
    }

    private static OrderEntity newOrder(Long cartId, OrderStatus status, ProductEntity product, int quantity) {
        OrderEntity order = new OrderEntity();
        order.setCartId(cartId);
        order.setStatus(status);
        order.setCreatedAt(Instant.parse("2026-11-01T10:00:00Z"));
        OrderItemEntity item = new OrderItemEntity();
        item.setProduct(product);
        item.setQuantity(quantity);
        item.setPrice(product.getPrice());
        order.addItem(item);
        return order;
    }
}
