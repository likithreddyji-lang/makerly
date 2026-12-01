package com.makerly.service;

import com.makerly.entity.OrderStatus;
import com.makerly.repository.OrderItemRepository;
import com.makerly.repository.ProductLikeRepository;
import com.makerly.repository.ProductViewRepository;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Aggregates engagement, sales, and rating metrics per product for feed ranking.
 */
@Service
public class ProductSignalProvider {

    public record ProductSignals(long likes, long views, long sales, double averageRating) {}

    private static final List<OrderStatus> PAID_STATUSES = List.of(
            OrderStatus.PAID, OrderStatus.PACKED, OrderStatus.SHIPPED, OrderStatus.DELIVERED
    );

    private final ProductLikeRepository likeRepo;
    private final ProductViewRepository viewRepo;
    private final OrderItemRepository orderItemRepo;

    public ProductSignalProvider(ProductLikeRepository likeRepo,
                                 ProductViewRepository viewRepo,
                                 OrderItemRepository orderItemRepo) {
        this.likeRepo = likeRepo;
        this.viewRepo = viewRepo;
        this.orderItemRepo = orderItemRepo;
    }

    public Map<Long, ProductSignals> loadAllSignals() {
        Map<Long, Long> likes = toLongMap(likeRepo.countLikesByProduct());
        Map<Long, Long> views = toLongMap(viewRepo.countViewsByProduct());
        Map<Long, Long> sales = toLongMap(orderItemRepo.sumPaidSalesByProduct(PAID_STATUSES));

        Map<Long, ProductSignals> result = new HashMap<>();
        java.util.Set<Long> allIds = new java.util.HashSet<>();
        allIds.addAll(likes.keySet());
        allIds.addAll(views.keySet());
        allIds.addAll(sales.keySet());

        for (Long pid : allIds) {
            result.put(pid, new ProductSignals(
                    likes.getOrDefault(pid, 0L),
                    views.getOrDefault(pid, 0L),
                    sales.getOrDefault(pid, 0L),
                    0.0
            ));
        }
        return result;
    }

    private Map<Long, Long> toLongMap(List<Object[]> rows) {
        Map<Long, Long> map = new HashMap<>();
        for (Object[] row : rows) {
            map.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
        }
        return map;
    }
}
