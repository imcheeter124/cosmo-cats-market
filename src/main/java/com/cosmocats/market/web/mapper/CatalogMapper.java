package com.cosmocats.market.web.mapper;

import com.cosmocats.market.domain.Category;
import com.cosmocats.market.domain.ProductSales;
import com.cosmocats.market.dto.CategoryResponse;
import com.cosmocats.market.dto.ProductSalesResponse;
import org.springframework.stereotype.Component;

@Component
public class CatalogMapper {

    public CategoryResponse toResponse(Category category) {
        return new CategoryResponse(category.getId(), category.getName());
    }

    public ProductSalesResponse toResponse(ProductSales sales) {
        return new ProductSalesResponse(sales.getProductId(), sales.getProductName(), sales.getTotalQuantity());
    }
}
