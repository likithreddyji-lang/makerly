package com.makerly.controller;

import com.makerly.dto.seller.MakerStoryDto;
import com.makerly.dto.seller.MakerStoryRequest;
import com.makerly.dto.seller.SellerApplicationRequest;
import com.makerly.dto.seller.SellerProfileDto;
import com.makerly.security.SecurityUtils;
import com.makerly.service.SellerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sellers")
public class SellerController {

    private final SellerService sellerService;

    public SellerController(SellerService sellerService) {
        this.sellerService = sellerService;
    }

    @PostMapping("/apply")
    public ResponseEntity<SellerProfileDto> apply(@Valid @RequestBody SellerApplicationRequest request) {
        Long userId = SecurityUtils.currentPrincipal().getId();
        return ResponseEntity.status(HttpStatus.CREATED).body(sellerService.apply(userId, request));
    }

    @GetMapping("/me")
    public ResponseEntity<SellerProfileDto> myProfile() {
        return ResponseEntity.ok(sellerService.getMyProfile(SecurityUtils.currentPrincipal().getId()));
    }

    @PutMapping("/me/story")
    @PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
    public ResponseEntity<MakerStoryDto> updateMyStory(@Valid @RequestBody MakerStoryRequest request) {
        return ResponseEntity.ok(sellerService.upsertMyStory(SecurityUtils.currentPrincipal().getId(), request));
    }

    @GetMapping("/{sellerId}")
    public ResponseEntity<SellerProfileDto> getPublicSeller(@PathVariable Long sellerId) {
        return ResponseEntity.ok(sellerService.getPublicSeller(sellerId));
    }

    @GetMapping("/{sellerId}/story")
    public ResponseEntity<MakerStoryDto> getPublicStory(@PathVariable Long sellerId) {
        return ResponseEntity.ok(sellerService.getPublicStory(sellerId));
    }
}
