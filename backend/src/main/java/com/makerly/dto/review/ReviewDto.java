package com.makerly.dto.review;

import com.makerly.entity.Review;
import java.time.Instant;

public record ReviewDto(
        Long id,
        Long productId,
        Long buyerId,
        String buyerName,
        int rating,
        String comment,
        Instant createdAt
) {
    public static ReviewDto from(Review r) {
        return new ReviewDto(
                r.getId(),
                r.getProduct().getId(),
                r.getBuyer().getId(),
                r.getBuyer().getFullName(),
                r.getRating(),
                r.getComment(),
                r.getCreatedAt()
        );
    }
}
