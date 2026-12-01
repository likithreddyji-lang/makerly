package com.makerly.controller;

import com.makerly.dto.product.ProductDto;
import com.makerly.security.SecurityUtils;
import com.makerly.service.ProductService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/{productId}")
    public ResponseEntity<ProductDto> getById(@PathVariable Long productId) {
        return ResponseEntity.ok(productService.getProductById(
                productId, SecurityUtils.currentUserIdOrNull(), SecurityUtils.isAdmin()));
    }
}
