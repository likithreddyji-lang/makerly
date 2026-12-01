package com.makerly.repository;

import com.makerly.entity.OrderItem;
import com.makerly.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    @Query("""
            SELECT oi.product.id, SUM(oi.quantity)
            FROM OrderItem oi
            WHERE oi.order.status IN :statuses
            GROUP BY oi.product.id
            """)
    List<Object[]> sumPaidSalesByProduct(@Param("statuses") List<OrderStatus> statuses);

    @Query("""
            SELECT oi FROM OrderItem oi
            JOIN FETCH oi.order o
            WHERE oi.seller.id = :sellerId AND o.status IN :statuses
            ORDER BY o.createdAt DESC
            """)
    List<OrderItem> findBySellerIdAndOrderStatuses(@Param("sellerId") Long sellerId,
                                                   @Param("statuses") List<OrderStatus> statuses);

    boolean existsByOrderBuyerIdAndProductIdAndOrderStatus(Long buyerId, Long productId, OrderStatus status);

    Optional<OrderItem> findFirstByOrderBuyerIdAndProductIdAndOrderStatus(Long buyerId, Long productId, OrderStatus status);
}
