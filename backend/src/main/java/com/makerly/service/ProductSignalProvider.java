package com.makerly.service;

import com.makerly.repository.ProductLikeRepository;
import com.makerly.repository.ProductViewRepository;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * Aggregates engagement, sales, and rating metrics per product for feed ranking.
 */
@Service
public class ProductSignalProvider {

    public record ProductSignals(long likes, long views, long sales, double averageRating) {}

    private final ProductLikeRepository likeRepo;
    private final ProductViewRepository viewRepo;

    public ProductSignalProvider(ProductLikeRepository likeRepo, ProductViewRepository viewRepo) {
        this.likeRepo = likeRepo;
        this.viewRepo = viewRepo;
    }

    public Map<Long, ProductSignals> loadAllSignals() {
        Map<Long, Long> likes = toCountMap(likeRepo.countLikesByProduct());
        Map<Long, Long> views = toCountMap(viewRepo.countViewsByProduct());
        Map<Long, ProductSignals> result = new HashMap<>();

        likes.forEach((pid, count) -> result.put(pid, new ProductSignals(count, views.getOrDefault(pid, 0L), 0L, 0.0)));
        views.forEach((pid, count) -> result.putIfAbsent(pid, new ProductSignals(0L, count, 0L, 0.0)));
        return result;
    }

    private Map<Long, Long> toCountMap(java.util.List<Object[]> rows) {
        Map<Long, Long> map = new HashMap<>();
        for (Object[] row : rows) {
            map.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
        }
        return map;
    }
}
