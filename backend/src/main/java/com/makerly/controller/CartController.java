package com.makerly.controller;

import com.makerly.dto.cart.CartDto;
import com.makerly.dto.cart.CartItemRequest;
import com.makerly.security.SecurityUtils;
import com.makerly.service.CartService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ResponseEntity<CartDto> getCart() {
        return ResponseEntity.ok(cartService.getCart(SecurityUtils.currentPrincipal().getId()));
    }

    @PostMapping("/items")
    public ResponseEntity<CartDto> addItem(@Valid @RequestBody CartItemRequest request) {
        return ResponseEntity.ok(cartService.addItem(SecurityUtils.currentPrincipal().getId(), request));
    }

    @PutMapping("/items/{productId}")
    public ResponseEntity<CartDto> updateQuantity(@PathVariable Long productId,
                                                  @RequestParam @Min(0) int quantity) {
        return ResponseEntity.ok(cartService.updateQuantity(
                SecurityUtils.currentPrincipal().getId(), productId, quantity));
    }

    @DeleteMapping("/items/{productId}")
    public ResponseEntity<CartDto> removeItem(@PathVariable Long productId) {
        return ResponseEntity.ok(cartService.removeItem(SecurityUtils.currentPrincipal().getId(), productId));
    }

    @DeleteMapping
    public ResponseEntity<Void> clearCart() {
        cartService.clearCart(SecurityUtils.currentPrincipal().getId());
        return ResponseEntity.noContent().build();
    }
}
