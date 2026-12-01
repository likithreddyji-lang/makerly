package com.makerly.repository;

import com.makerly.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByProductIdOrderByCreatedAtDesc(Long productId);
    Optional<Review> findByProductIdAndBuyerId(Long productId, Long buyerId);

    @Query("SELECT r.product.id, AVG(r.rating) FROM Review r GROUP BY r.product.id")
    List<Object[]> averageRatingByProduct();
}
