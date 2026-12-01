package com.cosmocats.market.service;

import com.cosmocats.market.domain.Order;
import com.cosmocats.market.domain.ProductSales;
import java.util.List;

public interface OrderService {

    /**
     * Places an order for a cart. Item prices are taken from the products at this moment.
     */
    Order placeOrder(Order order);

    Order getById(Long id);

    Order getByCartId(Long cartId);

    List<ProductSales> getBestSellingProducts(int limit);
}
