package com.makerly.repository;

import com.makerly.entity.ProductView;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProductViewRepository extends JpaRepository<ProductView, Long> {
    long countByProductId(Long productId);

    @Query("SELECT v.product.id, COUNT(v) FROM ProductView v GROUP BY v.product.id")
    List<Object[]> countViewsByProduct();
}
