package com.makerly.repository;

import com.makerly.entity.ProductLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface ProductLikeRepository extends JpaRepository<ProductLike, Long> {
    Optional<ProductLike> findByProductIdAndUserId(Long productId, Long userId);
    long countByProductId(Long productId);

    @Query("SELECT l.product.id, COUNT(l) FROM ProductLike l GROUP BY l.product.id")
    List<Object[]> countLikesByProduct();

    @Query("SELECT l.product.id FROM ProductLike l WHERE l.user.id = :userId")
    Set<Long> findLikedProductIdsByUserId(Long userId);
}
