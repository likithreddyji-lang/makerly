package com.makerly.controller;

import com.makerly.dto.seller.SellerProfileDto;
import com.makerly.dto.seller.SellerRejectRequest;
import com.makerly.entity.SellerStatus;
import com.makerly.security.SecurityUtils;
import com.makerly.service.SellerService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/sellers")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSellerController {

    private final SellerService sellerService;

    public AdminSellerController(SellerService sellerService) {
        this.sellerService = sellerService;
    }

    @GetMapping
    public ResponseEntity<List<SellerProfileDto>> list(@RequestParam(required = false) SellerStatus status) {
        return ResponseEntity.ok(sellerService.listForAdmin(status));
    }

    @PostMapping("/{sellerId}/approve")
    public ResponseEntity<SellerProfileDto> approve(@PathVariable Long sellerId) {
        return ResponseEntity.ok(sellerService.approve(sellerId, SecurityUtils.currentPrincipal().getId()));
    }

    @PostMapping("/{sellerId}/reject")
    public ResponseEntity<SellerProfileDto> reject(@PathVariable Long sellerId,
                                                   @Valid @RequestBody SellerRejectRequest request) {
        return ResponseEntity.ok(sellerService.reject(sellerId, SecurityUtils.currentPrincipal().getId(), request.reason()));
    }
}
