package com.makerly.dto.category;

import com.makerly.entity.Category;
import com.makerly.entity.ReturnPolicyDefault;

public record CategoryDto(
        Long id,
        String name,
        String slug,
        String description,
        boolean active,
        boolean defaultReturnable,
        int defaultReturnDays,
        int maxReturnDays
) {
    public static CategoryDto from(Category c, ReturnPolicyDefault rpd) {
        return new CategoryDto(
                c.getId(),
                c.getName(),
                c.getSlug(),
                c.getDescription(),
                c.isActive(),
                rpd != null && rpd.isDefaultReturnable(),
                rpd != null ? rpd.getDefaultDays() : 0,
                rpd != null ? rpd.getMaxDays() : 0
        );
    }
}
