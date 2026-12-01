package com.makerly.controller;

import com.makerly.dto.seller.SellerDashboardDto;
import com.makerly.security.SecurityUtils;
import com.makerly.service.SellerDashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/seller")
@PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
public class SellerDashboardController {

    private final SellerDashboardService dashboardService;

    public SellerDashboardController(SellerDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<SellerDashboardDto> getDashboard() {
        return ResponseEntity.ok(dashboardService.getDashboard(SecurityUtils.currentPrincipal().getId()));
    }
}
