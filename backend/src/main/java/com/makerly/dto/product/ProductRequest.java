package com.makerly.dto.product;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public record ProductRequest(
        @NotNull(message = "Category ID is required")
        Long categoryId,

        @NotBlank(message = "Title is required")
        @Size(min = 3, max = 200)
        String title,

        @NotBlank(message = "Description is required")
        @Size(min = 10, max = 5000)
        String description,

        @Positive(message = "Price must be greater than zero paise")
        long pricePaise,

        @Min(value = 0, message = "Stock cannot be negative")
        int stock,

        Boolean returnable,

        @Min(0) @Max(60)
        Integer returnWindowDays,

        @Size(max = 1000)
        String returnConditions,

        @Size(max = 5, message = "At most 5 images are allowed per product")
        @Valid
        List<ProductMediaRequest> media
) {}
