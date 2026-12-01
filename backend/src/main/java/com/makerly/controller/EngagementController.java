package com.makerly.controller;

import com.makerly.dto.product.ProductDto;
import com.makerly.security.SecurityUtils;
import com.makerly.service.EngagementService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class EngagementController {

    private final EngagementService engagementService;

    public EngagementController(EngagementService engagementService) {
        this.engagementService = engagementService;
    }

    @PostMapping("/products/{productId}/like")
    public ResponseEntity<Map<String, Object>> like(@PathVariable Long productId) {
        return ResponseEntity.ok(engagementService.likeProduct(productId, SecurityUtils.currentPrincipal().getId()));
    }

    @DeleteMapping("/products/{productId}/like")
    public ResponseEntity<Map<String, Object>> unlike(@PathVariable Long productId) {
        return ResponseEntity.ok(engagementService.unlikeProduct(productId, SecurityUtils.currentPrincipal().getId()));
    }

    @PostMapping("/products/{productId}/wishlist")
    public ResponseEntity<Map<String, Object>> addToWishlist(@PathVariable Long productId) {
        return ResponseEntity.ok(engagementService.addToWishlist(productId, SecurityUtils.currentPrincipal().getId()));
    }

    @DeleteMapping("/products/{productId}/wishlist")
    public ResponseEntity<Map<String, Object>> removeFromWishlist(@PathVariable Long productId) {
        return ResponseEntity.ok(engagementService.removeFromWishlist(productId, SecurityUtils.currentPrincipal().getId()));
    }

    @GetMapping("/wishlist")
    public ResponseEntity<List<ProductDto>> listWishlist() {
        return ResponseEntity.ok(engagementService.listWishlist(SecurityUtils.currentPrincipal().getId()));
    }

    @PostMapping("/products/{productId}/view")
    public ResponseEntity<Map<String, Object>> recordView(@PathVariable Long productId,
                                                          @RequestHeader(value = "X-Viewer-Key", required = false) String viewerKey,
                                                          HttpServletRequest request) {
        Long userId = SecurityUtils.currentUserIdOrNull();
        String key = (viewerKey != null && !viewerKey.isBlank()) ? viewerKey : request.getRemoteAddr();
        return ResponseEntity.ok(engagementService.recordView(productId, userId, key));
    }
}
