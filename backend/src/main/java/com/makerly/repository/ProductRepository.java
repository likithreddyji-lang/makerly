package com.makerly.repository;

import com.makerly.entity.Product;
import com.makerly.entity.ProductStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findBySellerIdOrderByCreatedAtDesc(Long sellerId);
    List<Product> findByStatusOrderByCreatedAtDesc(ProductStatus status);
    List<Product> findAllByOrderByCreatedAtDesc();
    List<Product> findByStatusAndCategoryIdOrderByCreatedAtDesc(ProductStatus status, Long categoryId);
}
