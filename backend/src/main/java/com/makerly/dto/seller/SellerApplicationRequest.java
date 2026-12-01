package com.makerly.dto.seller;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SellerApplicationRequest(
        @NotBlank(message = "Business name is required")
        @Size(min = 2, max = 200)
        String businessName,

        @NotBlank(message = "City or village is required")
        @Size(max = 120)
        String city,

        @NotBlank(message = "State is required")
        @Size(max = 120)
        String state,

        @NotBlank(message = "Craft or product type is required")
        @Size(max = 150)
        String craftType,

        @Size(max = 1000)
        String bio,

        @AssertTrue(message = "You must accept the declaration that all information provided is true.")
        boolean declarationAccepted
) {}
