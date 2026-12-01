package com.makerly.dto.review;

import java.util.List;

public record ProductReviewsResponse(
        double averageRating,
        int totalReviews,
        List<ReviewDto> reviews
) {}
