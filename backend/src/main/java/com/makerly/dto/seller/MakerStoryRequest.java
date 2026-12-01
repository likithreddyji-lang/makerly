package com.makerly.dto.seller;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MakerStoryRequest(
        @Size(max = 500)
        String photoUrl,

        @NotBlank(message = "Place is required")
        @Size(max = 200)
        String place,

        @NotBlank(message = "Maker story is required")
        @Size(max = 5000)
        String story,

        @NotBlank(message = "How it is made is required")
        @Size(max = 5000)
        String howMade
) {}
