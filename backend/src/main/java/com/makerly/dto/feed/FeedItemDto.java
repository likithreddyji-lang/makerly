package com.makerly.dto.feed;

import com.makerly.dto.product.ProductMediaDto;

import java.time.Instant;
import java.util.List;

public record FeedItemDto(
        Long id,
        String title,
        String description,
        long pricePaise,
        int stock,
        Long categoryId,
        String categoryName,
        Long sellerId,
        String sellerName,
        boolean sellerVerified,
        boolean returnable,
        int returnWindowDays,
        List<ProductMediaDto> media,
        long likeCount,
        long viewCount,
        long salesCount,
        double averageRating,
        boolean likedByMe,
        boolean wishlistedByMe,
        boolean newArrival,
        double rankingScore,
        Instant createdAt
) {}
