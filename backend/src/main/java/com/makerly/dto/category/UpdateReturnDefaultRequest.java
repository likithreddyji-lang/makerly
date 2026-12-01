package com.makerly.dto.category;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record UpdateReturnDefaultRequest(
        boolean defaultReturnable,
        @Min(0) @Max(60) int defaultDays,
        @Min(0) @Max(60) int maxDays
) {}
