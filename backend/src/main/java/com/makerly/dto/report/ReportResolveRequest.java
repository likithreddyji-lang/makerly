package com.makerly.dto.report;

import com.makerly.entity.ReportStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReportResolveRequest(
        @NotNull(message = "Resolution status is required")
        ReportStatus status,

        @Size(max = 1000)
        String adminNotes,

        boolean removeProduct
) {}
