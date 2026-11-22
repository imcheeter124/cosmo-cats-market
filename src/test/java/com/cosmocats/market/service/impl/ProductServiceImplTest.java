package com.cosmocats.market.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.cosmocats.market.domain.Product;
import com.cosmocats.market.repository.CategoryRepository;
import com.cosmocats.market.repository.OrderRepository;
import com.cosmocats.market.repository.ProductRepository;
import com.cosmocats.market.repository.entity.CategoryEntity;
import com.cosmocats.market.repository.entity.ProductEntity;
import com.cosmocats.market.service.exception.CategoryNotFoundException;
import com.cosmocats.market.service.exception.ProductAlreadyExistsException;
import com.cosmocats.market.service.exception.ProductInUseException;
import com.cosmocats.market.service.exception.ProductNotFoundException;
import com.cosmocats.market.service.mapper.EntityMapper;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductServiceImpl")
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private OrderRepository orderRepository;

    private ProductServiceImpl productService;

    private final CategoryEntity dairy = category(1L, "Cosmic dairy");

    @BeforeEach
    void setUp() {
        productService = new ProductServiceImpl(productRepository, categoryRepository, orderRepository, new EntityMapper());
    }

    @Test
    void shouldSaveNewProductInItsCategory() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(dairy));
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(invocation -> withId(invocation.getArgument(0), 52L));

        Product created = productService.create(product("Star Milk", 1L));

        ArgumentCaptor<ProductEntity> saved = ArgumentCaptor.forClass(ProductEntity.class);
        verify(productRepository).save(saved.capture());
        assertThat(saved.getValue().getCategory()).isSameAs(dairy);
        assertThat(saved.getValue().getPrice()).isEqualByComparingTo("12.50");
        assertThat(created.getId()).isEqualTo(52L);
        assertThat(created.getCategoryId()).isEqualTo(1L);
    }

    @Test
    void shouldNotSaveProductInUnknownCategory() {
        when(categoryRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.create(product("Ghost Milk", 999L)))
                .isInstanceOf(CategoryNotFoundException.class)
                .hasMessage("Category with id 999 does not exist");
        verify(productRepository, never()).save(any());
    }

    @Test
    void shouldNotSaveDuplicateProductInSameCategory() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(dairy));
        when(productRepository.existsByCategoryIdAndNameIgnoreCase(1L, "Star Milk")).thenReturn(true);

        assertThatThrownBy(() -> productService.create(product("Star Milk", 1L)))
                .isInstanceOf(ProductAlreadyExistsException.class)
                .hasMessage("Product \"Star Milk\" already exists in category 1");
        verify(productRepository, never()).save(any());
    }

    @Test
    void shouldReturnProductById() {
        when(productRepository.findById(52L)).thenReturn(Optional.of(entity(52L, "Star Milk", dairy)));

        assertThat(productService.getById(52L).getName()).isEqualTo("Star Milk");
    }

    @Test
    void shouldThrowWhenProductIsMissing() {
        when(productRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getById(42L))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessage("Product with id 42 not found");
    }

    @Test
    void shouldRequestPageSortedById() {
        Page<ProductEntity> page = new PageImpl<>(List.of(entity(52L, "Star Milk", dairy)), PageRequest.of(1, 1), 3);
        when(productRepository.findAll(any(Pageable.class))).thenReturn(page);

        Page<Product> result = productService.getPage(1, 1);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(productRepository).findAll(pageable.capture());
        assertThat(pageable.getValue()).isEqualTo(PageRequest.of(1, 1, Sort.by("id")));
        assertThat(result.getTotalElements()).isEqualTo(3);
        assertThat(result.getContent()).extracting(Product::getName).containsExactly("Star Milk");
    }

    @Test
    void shouldUpdateManagedEntityWithoutExplicitSave() {
        ProductEntity existing = entity(52L, "Star Milk", dairy);
        CategoryEntity toys = category(2L, "Anti-gravity toys");
        when(productRepository.findById(52L)).thenReturn(Optional.of(existing));
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(toys));

        Product updated = productService.update(52L, product("Star Milk Deluxe", 2L));

        assertThat(existing.getName()).isEqualTo("Star Milk Deluxe");
        assertThat(existing.getCategory()).isSameAs(toys);
        assertThat(updated.getId()).isEqualTo(52L);
        verify(productRepository, never()).save(any());
    }

    @Test
    void shouldNotUpdateMissingProduct() {
        when(productRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.update(42L, product("Star Milk", 1L)))
                .isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void shouldNotUpdateToNameTakenByAnotherProduct() {
        ProductEntity existing = entity(52L, "Star Milk", dairy);
        when(productRepository.findById(52L)).thenReturn(Optional.of(existing));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(dairy));
        when(productRepository.existsByCategoryIdAndNameIgnoreCaseAndIdNot(1L, "Moon Milk", 52L)).thenReturn(true);

        assertThatThrownBy(() -> productService.update(52L, product("Moon Milk", 1L)))
                .isInstanceOf(ProductAlreadyExistsException.class);
        assertThat(existing.getName()).isEqualTo("Star Milk");
    }

    @Test
    void shouldDeleteProductThatIsNotInOrders() {
        when(orderRepository.existsByItems_Product_Id(52L)).thenReturn(false);

        productService.delete(52L);

        verify(productRepository).deleteById(52L);
    }

    @Test
    void shouldNotDeleteProductThatIsInOrders() {
        when(orderRepository.existsByItems_Product_Id(52L)).thenReturn(true);

        assertThatThrownBy(() -> productService.delete(52L))
                .isInstanceOf(ProductInUseException.class);
        verify(productRepository, never()).deleteById(any());
    }

    private static Product product(String name, Long categoryId) {
        return Product.builder()
                .name(name)
                .description("Description of " + name)
                .price(new BigDecimal("12.50"))
                .categoryId(categoryId)
                .build();
    }

    private static CategoryEntity category(Long id, String name) {
        CategoryEntity category = new CategoryEntity();
        category.setId(id);
        category.setName(name);
        return category;
    }

    private static ProductEntity entity(Long id, String name, CategoryEntity category) {
        ProductEntity entity = new ProductEntity();
        entity.setId(id);
        entity.setName(name);
        entity.setPrice(new BigDecimal("12.50"));
        entity.setCategory(category);
        return entity;
    }

    private static ProductEntity withId(ProductEntity entity, Long id) {
        entity.setId(id);
        return entity;
    }
}
