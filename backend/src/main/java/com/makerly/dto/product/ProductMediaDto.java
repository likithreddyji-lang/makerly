package com.makerly.dto.product;

import com.makerly.entity.MediaType;
import com.makerly.entity.ProductMedia;

public record ProductMediaDto(
        Long id,
        MediaType type,
        String url,
        String publicId,
        int sortOrder
) {
    public static ProductMediaDto from(ProductMedia pm) {
        return new ProductMediaDto(pm.getId(), pm.getType(), pm.getUrl(), pm.getPublicId(), pm.getSortOrder());
    }
}
