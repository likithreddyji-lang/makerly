package com.makerly.controller;

import com.makerly.dto.category.CategoryDto;
import com.makerly.dto.category.CreateCategoryRequest;
import com.makerly.dto.category.UpdateReturnDefaultRequest;
import com.makerly.dto.product.ProductDto;
import com.makerly.dto.product.ProductRemoveRequest;
import com.makerly.entity.ProductStatus;
import com.makerly.security.SecurityUtils;
import com.makerly.service.CategoryService;
import com.makerly.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCatalogController {

    private final CategoryService categoryService;
    private final ProductService productService;

    public AdminCatalogController(CategoryService categoryService, ProductService productService) {
        this.categoryService = categoryService;
        this.productService = productService;
    }

    @GetMapping("/categories")
    public ResponseEntity<List<CategoryDto>> listCategories() {
        return ResponseEntity.ok(categoryService.listAllForAdmin());
    }

    @PostMapping("/categories")
    public ResponseEntity<CategoryDto> createCategory(@Valid @RequestBody CreateCategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(categoryService.createCategory(SecurityUtils.currentPrincipal().getId(), request));
    }

    @PutMapping("/categories/{categoryId}/return-defaults")
    public ResponseEntity<CategoryDto> updateReturnDefaults(@PathVariable Long categoryId,
                                                            @Valid @RequestBody UpdateReturnDefaultRequest request) {
        return ResponseEntity.ok(categoryService.updateReturnDefaults(
                SecurityUtils.currentPrincipal().getId(), categoryId, request));
    }

    @GetMapping("/products")
    public ResponseEntity<List<ProductDto>> listProducts(@RequestParam(required = false) ProductStatus status) {
        return ResponseEntity.ok(productService.listForAdmin(status));
    }

    @PostMapping("/products/{productId}/approve")
    public ResponseEntity<ProductDto> approveProduct(@PathVariable Long productId) {
        return ResponseEntity.ok(productService.approveProduct(productId, SecurityUtils.currentPrincipal().getId()));
    }

    @PostMapping("/products/{productId}/remove")
    public ResponseEntity<ProductDto> removeProduct(@PathVariable Long productId,
                                                    @Valid @RequestBody ProductRemoveRequest request) {
        return ResponseEntity.ok(productService.removeProduct(
                productId, SecurityUtils.currentPrincipal().getId(), request.reason()));
    }
}
