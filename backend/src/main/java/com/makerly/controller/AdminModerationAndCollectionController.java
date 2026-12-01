package com.makerly.controller;

import com.makerly.dto.collection.CollectionDto;
import com.makerly.dto.collection.CollectionRequest;
import com.makerly.dto.report.ReportDto;
import com.makerly.dto.report.ReportResolveRequest;
import com.makerly.entity.ReportStatus;
import com.makerly.security.SecurityUtils;
import com.makerly.service.CollectionService;
import com.makerly.service.ReportService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminModerationAndCollectionController {

    private final ReportService reportService;
    private final CollectionService collectionService;

    public AdminModerationAndCollectionController(ReportService reportService, CollectionService collectionService) {
        this.reportService = reportService;
        this.collectionService = collectionService;
    }

    @GetMapping("/reports")
    public ResponseEntity<List<ReportDto>> listReports(@RequestParam(required = false) ReportStatus status) {
        return ResponseEntity.ok(reportService.listForAdmin(status));
    }

    @PostMapping("/reports/{reportId}/resolve")
    public ResponseEntity<ReportDto> resolveReport(@PathVariable Long reportId,
                                                   @Valid @RequestBody ReportResolveRequest request) {
        return ResponseEntity.ok(reportService.resolveReport(
                reportId, SecurityUtils.currentPrincipal().getId(), request));
    }

    @GetMapping("/collections")
    public ResponseEntity<List<CollectionDto>> listCollections() {
        return ResponseEntity.ok(collectionService.listAllForAdmin());
    }

    @PostMapping("/collections")
    public ResponseEntity<CollectionDto> createCollection(@Valid @RequestBody CollectionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(collectionService.create(SecurityUtils.currentPrincipal().getId(), request));
    }

    @PutMapping("/collections/{collectionId}")
    public ResponseEntity<CollectionDto> updateCollection(@PathVariable Long collectionId,
                                                          @Valid @RequestBody CollectionRequest request) {
        return ResponseEntity.ok(collectionService.update(
                SecurityUtils.currentPrincipal().getId(), collectionId, request));
    }
}
