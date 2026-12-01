package com.makerly.repository;

import com.makerly.entity.WishlistItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface WishlistRepository extends JpaRepository<WishlistItem, Long> {
    Optional<WishlistItem> findByProductIdAndUserId(Long productId, Long userId);
    List<WishlistItem> findByUserIdOrderByCreatedAtDesc(Long userId);

    @Query("SELECT w.product.id FROM WishlistItem w WHERE w.user.id = :userId")
    Set<Long> findWishlistedProductIdsByUserId(Long userId);
}
