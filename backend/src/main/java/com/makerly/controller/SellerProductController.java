package com.makerly.controller;

import com.makerly.dto.product.ProductDto;
import com.makerly.dto.product.ProductRequest;
import com.makerly.security.SecurityUtils;
import com.makerly.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/seller/products")
@PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
public class SellerProductController {

    private final ProductService productService;

    public SellerProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public ResponseEntity<List<ProductDto>> listMine() {
        return ResponseEntity.ok(productService.listSellerProducts(SecurityUtils.currentPrincipal().getId()));
    }

    @PostMapping
    public ResponseEntity<ProductDto> create(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productService.createProduct(SecurityUtils.currentPrincipal().getId(), request));
    }

    @PutMapping("/{productId}")
    public ResponseEntity<ProductDto> update(@PathVariable Long productId,
                                             @Valid @RequestBody ProductRequest request) {
        return ResponseEntity.ok(productService.updateProduct(
                SecurityUtils.currentPrincipal().getId(), productId, request));
    }
}
