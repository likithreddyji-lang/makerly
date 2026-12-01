package com.makerly.controller;

import com.makerly.dto.report.ReportDto;
import com.makerly.dto.report.ReportRequest;
import com.makerly.dto.review.ProductReviewsResponse;
import com.makerly.dto.review.ReviewDto;
import com.makerly.dto.review.ReviewRequest;
import com.makerly.security.SecurityUtils;
import com.makerly.service.ReportService;
import com.makerly.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products/{productId}")
public class ReviewAndReportController {

    private final ReviewService reviewService;
    private final ReportService reportService;

    public ReviewAndReportController(ReviewService reviewService, ReportService reportService) {
        this.reviewService = reviewService;
        this.reportService = reportService;
    }

    @GetMapping("/reviews")
    public ResponseEntity<ProductReviewsResponse> listReviews(@PathVariable Long productId) {
        return ResponseEntity.ok(reviewService.listProductReviews(productId));
    }

    @PostMapping("/reviews")
    public ResponseEntity<ReviewDto> createReview(@PathVariable Long productId,
                                                  @Valid @RequestBody ReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.createReview(productId, SecurityUtils.currentPrincipal().getId(), request));
    }

    @PostMapping("/report")
    public ResponseEntity<ReportDto> reportProduct(@PathVariable Long productId,
                                                   @Valid @RequestBody ReportRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reportService.createReport(productId, SecurityUtils.currentPrincipal().getId(), request));
    }
}
