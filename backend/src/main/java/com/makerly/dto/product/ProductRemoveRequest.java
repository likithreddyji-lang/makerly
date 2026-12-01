package com.makerly.dto.product;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProductRemoveRequest(
        @NotBlank(message = "Removal reason is required")
        @Size(max = 500)
        String reason
) {}
