package com.makerly.dto.category;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCategoryRequest(
        @NotBlank(message = "Category name is required")
        @Size(min = 2, max = 120)
        String name,

        @Size(max = 500)
        String description,

        boolean defaultReturnable,

        @Min(0) @Max(60)
        int defaultDays,

        @Min(0) @Max(60)
        int maxDays
) {}
