package com.makerly.service;

import com.makerly.dto.cart.CartDto;
import com.makerly.dto.cart.CartItemRequest;
import com.makerly.entity.*;
import com.makerly.exception.BadRequestException;
import com.makerly.exception.ResourceNotFoundException;
import com.makerly.repository.CartItemRepository;
import com.makerly.repository.ProductRepository;
import com.makerly.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CartService {

    public static final long FREE_SHIPPING_THRESHOLD_PAISE = 99_900L; // Rs 999
    public static final long FLAT_SHIPPING_PAISE = 4_900L; // Rs 49

    private final CartItemRepository cartRepo;
    private final ProductRepository productRepo;
    private final UserRepository userRepo;

    public CartService(CartItemRepository cartRepo, ProductRepository productRepo, UserRepository userRepo) {
        this.cartRepo = cartRepo;
        this.productRepo = productRepo;
        this.userRepo = userRepo;
    }

    @Transactional(readOnly = true)
    public CartDto getCart(Long userId) {
        List<CartItem> items = cartRepo.findByUserIdOrderByCreatedAtAsc(userId);
        List<CartDto.CartLineDto> lines = items.stream()
                .map(ci -> {
                    Product p = ci.getProduct();
                    String img = p.getMedia().isEmpty() ? null : p.getMedia().get(0).getUrl();
                    long lineTotal = p.getPricePaise() * ci.getQuantity();
                    return new CartDto.CartLineDto(
                            p.getId(),
                            p.getTitle(),
                            img,
                            p.getSeller().getBusinessName(),
                            p.getPricePaise(),
                            ci.getQuantity(),
                            lineTotal,
                            p.getStock(),
                            p.isReturnable(),
                            p.getReturnWindowDays(),
                            p.getReturnConditions()
                    );
                })
                .toList();

        long subtotal = lines.stream().mapToLong(CartDto.CartLineDto::lineTotalPaise).sum();
        long shipping = computeShippingPaise(subtotal);
        return new CartDto(lines, subtotal, shipping, subtotal + shipping);
    }

    @Transactional
    public CartDto addItem(Long userId, CartItemRequest req) {
        Product product = requireBuyableProduct(req.productId());
        CartItem item = cartRepo.findByUserIdAndProductId(userId, product.getId()).orElse(null);
        int desiredQty = (item != null ? item.getQuantity() : 0) + req.quantity();
        if (desiredQty > product.getStock()) {
            throw new BadRequestException("Requested quantity exceeds available stock (" + product.getStock() + ").");
        }
        if (item == null) {
            item = new CartItem();
            item.setUser(userRepo.getReferenceById(userId));
            item.setProduct(product);
        }
        item.setQuantity(desiredQty);
        cartRepo.save(item);
        return getCart(userId);
    }

    @Transactional
    public CartDto updateQuantity(Long userId, Long productId, int quantity) {
        if (quantity <= 0) {
            cartRepo.findByUserIdAndProductId(userId, productId).ifPresent(cartRepo::delete);
            return getCart(userId);
        }
        Product product = requireBuyableProduct(productId);
        if (quantity > product.getStock()) {
            throw new BadRequestException("Requested quantity exceeds available stock (" + product.getStock() + ").");
        }
        CartItem item = cartRepo.findByUserIdAndProductId(userId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found in cart."));
        item.setQuantity(quantity);
        cartRepo.save(item);
        return getCart(userId);
    }

    @Transactional
    public CartDto removeItem(Long userId, Long productId) {
        cartRepo.findByUserIdAndProductId(userId, productId).ifPresent(cartRepo::delete);
        return getCart(userId);
    }

    @Transactional
    public void clearCart(Long userId) {
        cartRepo.deleteByUserId(userId);
    }

    public static long computeShippingPaise(long subtotalPaise) {
        if (subtotalPaise <= 0) {
            return 0L;
        }
        return subtotalPaise >= FREE_SHIPPING_THRESHOLD_PAISE ? 0L : FLAT_SHIPPING_PAISE;
    }

    private Product requireBuyableProduct(Long productId) {
        Product product = productRepo.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
        if (product.getStatus() != ProductStatus.LIVE) {
            throw new BadRequestException("This product is not available for purchase.");
        }
        if (product.getStock() <= 0) {
            throw new BadRequestException("This product is currently out of stock.");
        }
        return product;
    }
}
