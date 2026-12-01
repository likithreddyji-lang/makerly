package com.makerly.service;

import com.makerly.dto.report.ReportDto;
import com.makerly.dto.report.ReportRequest;
import com.makerly.dto.report.ReportResolveRequest;
import com.makerly.entity.*;
import com.makerly.exception.ResourceNotFoundException;
import com.makerly.repository.ProductRepository;
import com.makerly.repository.ReportRepository;
import com.makerly.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class ReportService {

    private final ReportRepository reportRepo;
    private final ProductRepository productRepo;
    private final UserRepository userRepo;
    private final AuditLogService auditLogService;

    public ReportService(ReportRepository reportRepo,
                         ProductRepository productRepo,
                         UserRepository userRepo,
                         AuditLogService auditLogService) {
        this.reportRepo = reportRepo;
        this.productRepo = productRepo;
        this.userRepo = userRepo;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public ReportDto createReport(Long productId, Long reporterId, ReportRequest req) {
        Product product = productRepo.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));

        Report report = new Report();
        report.setProduct(product);
        report.setReporter(userRepo.getReferenceById(reporterId));
        report.setReason(req.reason().trim());
        report.setStatus(ReportStatus.OPEN);
        return ReportDto.from(reportRepo.save(report));
    }

    @Transactional(readOnly = true)
    public List<ReportDto> listForAdmin(ReportStatus status) {
        List<Report> list = status != null
                ? reportRepo.findByStatusOrderByCreatedAtAsc(status)
                : reportRepo.findAllByOrderByCreatedAtDesc();
        return list.stream().map(ReportDto::from).toList();
    }

    @Transactional
    public ReportDto resolveReport(Long reportId, Long adminUserId, ReportResolveRequest req) {
        Report report = reportRepo.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found."));

        report.setStatus(req.status());
        report.setAdminNotes(req.adminNotes() != null ? req.adminNotes().trim() : null);
        report.setResolvedBy(adminUserId);
        report.setResolvedAt(Instant.now());
        report = reportRepo.save(report);

        if (req.removeProduct()) {
            Product product = report.getProduct();
            product.setStatus(ProductStatus.REMOVED);
            product.setRemovalReason(req.adminNotes() != null && !req.adminNotes().isBlank()
                    ? req.adminNotes().trim()
                    : "Removed following user report #" + reportId);
            productRepo.save(product);
        }

        auditLogService.log(adminUserId, "REPORT_RESOLVED", "REPORT", reportId,
                "status=" + req.status() + ", removeProduct=" + req.removeProduct());
        return ReportDto.from(report);
    }
}
