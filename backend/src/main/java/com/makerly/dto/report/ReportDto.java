package com.makerly.dto.report;

import com.makerly.entity.Report;
import com.makerly.entity.ReportStatus;
import java.time.Instant;

public record ReportDto(
        Long id,
        Long productId,
        String productTitle,
        Long reporterId,
        String reporterName,
        String reason,
        ReportStatus status,
        String adminNotes,
        Long resolvedBy,
        Instant resolvedAt,
        Instant createdAt
) {
    public static ReportDto from(Report r) {
        return new ReportDto(
                r.getId(),
                r.getProduct().getId(),
                r.getProduct().getTitle(),
                r.getReporter().getId(),
                r.getReporter().getFullName(),
                r.getReason(),
                r.getStatus(),
                r.getAdminNotes(),
                r.getResolvedBy(),
                r.getResolvedAt(),
                r.getCreatedAt()
        );
    }
}
