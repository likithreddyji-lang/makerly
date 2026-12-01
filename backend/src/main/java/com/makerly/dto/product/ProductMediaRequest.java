package com.makerly.dto.product;

import com.makerly.entity.MediaType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProductMediaRequest(
        @NotNull(message = "Media type is required")
        MediaType type,

        @NotBlank(message = "Media URL is required")
        @Size(max = 500)
        String url,

        @Size(max = 255)
        String publicId,

        int sortOrder
) {}
