package com.cosmocats.market.service;

import com.cosmocats.market.domain.Product;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;

public interface ProductService {

    @PreAuthorize("hasRole('ADMIN')")
    Product create(Product product);

    Product getById(Long id);

    Page<Product> getPage(int page, int size);

    @PreAuthorize("hasRole('ADMIN')")
    Product update(Long id, Product product);

    @PreAuthorize("hasRole('ADMIN')")
    void delete(Long id);
}
