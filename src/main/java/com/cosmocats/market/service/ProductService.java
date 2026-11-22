package com.cosmocats.market.service;

import com.cosmocats.market.domain.Product;
import org.springframework.data.domain.Page;

public interface ProductService {

    Product create(Product product);

    Product getById(Long id);

    Page<Product> getPage(int page, int size);

    Product update(Long id, Product product);

    void delete(Long id);
}
