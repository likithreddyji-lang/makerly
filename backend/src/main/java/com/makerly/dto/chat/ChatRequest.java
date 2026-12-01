package com.makerly.dto.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatRequest(
        @NotBlank(message = "Question is required")
        @Size(max = 1000, message = "Question cannot exceed 1000 characters")
        String question,

        @Size(max = 100)
        String sessionId
) {}
