package com.makerly.service;

import com.makerly.entity.OrderStatus;
import com.makerly.repository.OrderItemRepository;
import com.makerly.repository.ProductLikeRepository;
import com.makerly.repository.ProductViewRepository;
import com.makerly.repository.ReviewRepository;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Aggregates engagement, sales, and rating metrics per product for feed ranking and dashboards.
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
    private final ReviewRepository reviewRepo;

    public ProductSignalProvider(ProductLikeRepository likeRepo,
                                 ProductViewRepository viewRepo,
                                 OrderItemRepository orderItemRepo,
                                 ReviewRepository reviewRepo) {
        this.likeRepo = likeRepo;
        this.viewRepo = viewRepo;
        this.orderItemRepo = orderItemRepo;
        this.reviewRepo = reviewRepo;
    }

    public Map<Long, ProductSignals> loadAllSignals() {
        Map<Long, Long> likes = toLongMap(likeRepo.countLikesByProduct());
        Map<Long, Long> views = toLongMap(viewRepo.countViewsByProduct());
        Map<Long, Long> sales = toLongMap(orderItemRepo.sumPaidSalesByProduct(PAID_STATUSES));
        Map<Long, Double> ratings = toDoubleMap(reviewRepo.averageRatingByProduct());

        Set<Long> allIds = new HashSet<>();
        allIds.addAll(likes.keySet());
        allIds.addAll(views.keySet());
        allIds.addAll(sales.keySet());
        allIds.addAll(ratings.keySet());

        Map<Long, ProductSignals> result = new HashMap<>();
        for (Long pid : allIds) {
            result.put(pid, new ProductSignals(
                    likes.getOrDefault(pid, 0L),
                    views.getOrDefault(pid, 0L),
                    sales.getOrDefault(pid, 0L),
                    ratings.getOrDefault(pid, 0.0)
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

    private Map<Long, Double> toDoubleMap(List<Object[]> rows) {
        Map<Long, Double> map = new HashMap<>();
        for (Object[] row : rows) {
            map.put(((Number) row[0]).longValue(), ((Number) row[1]).doubleValue());
        }
        return map;
    }
}
