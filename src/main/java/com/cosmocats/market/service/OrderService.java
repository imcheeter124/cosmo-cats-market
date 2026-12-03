package com.cosmocats.market.service;

import com.cosmocats.market.domain.Order;
import com.cosmocats.market.domain.ProductSales;
import java.util.List;
import org.springframework.security.access.prepost.PostAuthorize;

public interface OrderService {

    String OWNER_OR_ADMIN = "hasRole('ADMIN') or returnObject.customerId == authentication.name";

    /**
     * Places an order for a cart. Item prices are taken from the products at this moment.
     */
    Order placeOrder(Order order);

    /**
     * A customer can only see their own orders, an admin can see any order.
     * The check needs the loaded order, that's why it runs after the method ({@code @PostAuthorize}).
     */
    @PostAuthorize(OWNER_OR_ADMIN)
    Order getById(Long id);

    @PostAuthorize(OWNER_OR_ADMIN)
    Order getByCartId(Long cartId);

    List<ProductSales> getBestSellingProducts(int limit);
}
