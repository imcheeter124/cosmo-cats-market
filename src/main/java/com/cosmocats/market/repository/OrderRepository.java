package com.cosmocats.market.repository;

import com.cosmocats.market.common.OrderStatus;
import com.cosmocats.market.repository.entity.OrderEntity;
import com.cosmocats.market.repository.projection.ProductSalesProjection;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<OrderEntity, Long>, NaturalIdRepository<OrderEntity, Long> {

    boolean existsByItems_Product_Id(Long productId);

    /**
     * Report for the Intergalactic committee: products sold the most, ignoring orders with the given status.
     */
    @Query("""
            select p.id as productId, p.name as productName, sum(i.quantity) as totalQuantity
            from OrderItemEntity i
            join i.product p
            join i.order o
            where o.status <> :excludedStatus
            group by p.id, p.name
            order by sum(i.quantity) desc, p.name asc
            """)
    List<ProductSalesProjection> findBestSellingProducts(@Param("excludedStatus") OrderStatus excludedStatus,
                                                         Pageable pageable);
}
