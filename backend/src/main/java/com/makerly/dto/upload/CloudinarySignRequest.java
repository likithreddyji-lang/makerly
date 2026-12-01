package com.makerly.dto.upload;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record CloudinarySignRequest(
        @NotBlank(message = "File format (jpg, jpeg, png, webp) is required")
        String format,

        @Min(value = 1, message = "File size must be positive")
        long fileSizeBytes
) {}
