package com.makerly.dto.product;

import com.makerly.entity.Product;
import com.makerly.entity.ProductStatus;

import java.time.Instant;
import java.util.List;

public record ProductDto(
        Long id,
        Long sellerId,
        String sellerName,
        boolean sellerVerified,
        Long categoryId,
        String categoryName,
        String title,
        String description,
        long pricePaise,
        int stock,
        ProductStatus status,
        String removalReason,
        boolean returnable,
        int returnWindowDays,
        String returnConditions,
        List<ProductMediaDto> media,
        Instant createdAt,
        Instant updatedAt
) {
    public static ProductDto from(Product p) {
        return new ProductDto(
                p.getId(),
                p.getSeller().getId(),
                p.getSeller().getBusinessName(),
                p.getSeller().isVerified(),
                p.getCategory().getId(),
                p.getCategory().getName(),
                p.getTitle(),
                p.getDescription(),
                p.getPricePaise(),
                p.getStock(),
                p.getStatus(),
                p.getRemovalReason(),
                p.isReturnable(),
                p.getReturnWindowDays(),
                p.getReturnConditions(),
                p.getMedia().stream().map(ProductMediaDto::from).toList(),
                p.getCreatedAt(),
                p.getUpdatedAt()
        );
    }
}
