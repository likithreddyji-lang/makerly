package com.makerly.dto.report;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReportRequest(
        @NotBlank(message = "Reason is required")
        @Size(min = 5, max = 1000)
        String reason
) {}
