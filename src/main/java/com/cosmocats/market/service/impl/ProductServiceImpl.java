package com.cosmocats.market.service.impl;

import com.cosmocats.market.domain.Product;
import com.cosmocats.market.repository.CategoryRepository;
import com.cosmocats.market.repository.OrderRepository;
import com.cosmocats.market.repository.ProductRepository;
import com.cosmocats.market.repository.entity.CategoryEntity;
import com.cosmocats.market.repository.entity.ProductEntity;
import com.cosmocats.market.service.ProductService;
import com.cosmocats.market.service.exception.CategoryNotFoundException;
import com.cosmocats.market.service.exception.ProductAlreadyExistsException;
import com.cosmocats.market.service.exception.ProductInUseException;
import com.cosmocats.market.service.exception.ProductNotFoundException;
import com.cosmocats.market.service.mapper.EntityMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final OrderRepository orderRepository;
    private final EntityMapper entityMapper;

    @Override
    @Transactional
    public Product create(Product product) {
        CategoryEntity category = findCategory(product.getCategoryId());
        if (productRepository.existsByCategoryIdAndNameIgnoreCase(category.getId(), product.getName())) {
            throw new ProductAlreadyExistsException(product.getName(), category.getId());
        }

        ProductEntity saved = productRepository.save(entityMapper.toEntity(product, category));
        log.info("Created product id={} name={}", saved.getId(), saved.getName());
        return entityMapper.toDomain(saved);
    }

    @Override
    public Product getById(Long id) {
        return productRepository.findById(id)
                .map(entityMapper::toDomain)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Override
    public Page<Product> getPage(int page, int size) {
        return productRepository.findAll(PageRequest.of(page, size, Sort.by("id")))
                .map(entityMapper::toDomain);
    }

    @Override
    @Transactional
    public Product update(Long id, Product product) {
        ProductEntity entity = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        CategoryEntity category = findCategory(product.getCategoryId());
        if (productRepository.existsByCategoryIdAndNameIgnoreCaseAndIdNot(category.getId(), product.getName(), id)) {
            throw new ProductAlreadyExistsException(product.getName(), category.getId());
        }

        // The entity is managed inside the transaction, changes are flushed on commit without save()
        entityMapper.copyToEntity(product, category, entity);
        log.info("Updated product id={}", id);
        return entityMapper.toDomain(entity);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (orderRepository.existsByItems_Product_Id(id)) {
            throw new ProductInUseException(id);
        }
        productRepository.deleteById(id);
        log.info("Deleted product id={}", id);
    }

    private CategoryEntity findCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new CategoryNotFoundException(categoryId));
    }
}
