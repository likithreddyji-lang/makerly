package com.makerly.dto.collection;

import com.makerly.dto.product.ProductDto;
import com.makerly.entity.FestivalCollection;
import com.makerly.entity.ProductStatus;

import java.time.Instant;
import java.util.List;

public record CollectionDto(
        Long id,
        String name,
        String slug,
        String description,
        String bannerImageUrl,
        Instant startDate,
        Instant endDate,
        boolean active,
        List<ProductDto> products
) {
    public static CollectionDto from(FestivalCollection c, boolean liveProductsOnly) {
        List<ProductDto> prods = c.getCollectionProducts().stream()
                .map(cp -> cp.getProduct())
                .filter(p -> !liveProductsOnly || p.getStatus() == ProductStatus.LIVE)
                .map(ProductDto::from)
                .toList();
        return new CollectionDto(
                c.getId(),
                c.getName(),
                c.getSlug(),
                c.getDescription(),
                c.getBannerImageUrl(),
                c.getStartDate(),
                c.getEndDate(),
                c.isActive(),
                prods
        );
    }
}
