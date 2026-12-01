package com.makerly.dto.seller;

import com.makerly.entity.ProductStatus;
import java.util.List;

public record SellerDashboardDto(
        long totalViews,
        long totalLikes,
        long totalOrders,
        long totalRevenuePaise,
        List<ProductStatDto> products
) {
    public record ProductStatDto(
            Long productId,
            String title,
            ProductStatus status,
            int stock,
            long views,
            long likes,
            long orders,
            long unitsSold,
            long revenuePaise,
            double averageRating
    ) {}
}
