package com.makerly.dto.collection;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public record CollectionRequest(
        @NotBlank(message = "Collection name is required")
        @Size(min = 2, max = 150)
        String name,

        @Size(max = 1000)
        String description,

        @Size(max = 500)
        String bannerImageUrl,

        @NotNull(message = "Start date is required")
        Instant startDate,

        @NotNull(message = "End date is required")
        Instant endDate,

        boolean active,

        List<Long> productIds
) {}
