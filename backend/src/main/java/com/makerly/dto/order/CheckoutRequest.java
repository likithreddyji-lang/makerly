package com.makerly.dto.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CheckoutRequest(
        @NotBlank(message = "Recipient name is required")
        @Size(max = 150)
        String shippingName,

        @NotBlank(message = "Phone number is required")
        @Size(min = 10, max = 20)
        String shippingPhone,

        @NotBlank(message = "Address line 1 is required")
        @Size(max = 255)
        String shippingAddressLine1,

        @Size(max = 255)
        String shippingAddressLine2,

        @NotBlank(message = "City is required")
        @Size(max = 120)
        String shippingCity,

        @NotBlank(message = "State is required")
        @Size(max = 120)
        String shippingState,

        @NotBlank(message = "PIN code is required")
        @Size(min = 6, max = 12)
        String shippingPincode,

        boolean isGift,

        @Size(max = 500)
        String giftMessage
) {}
