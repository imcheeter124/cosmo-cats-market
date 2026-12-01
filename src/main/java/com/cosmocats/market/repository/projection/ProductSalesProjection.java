package com.cosmocats.market.repository.projection;

/**
 * Only the three columns the sales report needs, instead of loading whole order and product entities.
 */
public interface ProductSalesProjection {

    Long getProductId();

    String getProductName();

    Long getTotalQuantity();
}
