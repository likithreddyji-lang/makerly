package com.makerly.repository;

import com.makerly.entity.Product;
import com.makerly.entity.ProductStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findBySellerIdOrderByCreatedAtDesc(Long sellerId);
    List<Product> findByStatusOrderByCreatedAtDesc(ProductStatus status);
    List<Product> findAllByOrderByCreatedAtDesc();
    List<Product> findByStatusAndCategoryIdOrderByCreatedAtDesc(ProductStatus status, Long categoryId);

    @Query("""
            SELECT p FROM Product p
            JOIN FETCH p.seller s
            JOIN FETCH p.category c
            WHERE p.status = com.makerly.entity.ProductStatus.LIVE
              AND (:categoryId IS NULL OR c.id = :categoryId)
              AND (:q IS NULL OR LOWER(p.title) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(p.description) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(s.businessName) LIKE LOWER(CONCAT('%', :q, '%')))
            """)
    List<Product> findLiveForFeed(@Param("categoryId") Long categoryId, @Param("q") String q);
}
