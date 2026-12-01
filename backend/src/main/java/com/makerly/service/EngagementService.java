package com.makerly.service;

import com.makerly.dto.product.ProductDto;
import com.makerly.entity.*;
import com.makerly.exception.ResourceNotFoundException;
import com.makerly.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class EngagementService {

    private final ProductRepository productRepo;
    private final UserRepository userRepo;
    private final ProductLikeRepository likeRepo;
    private final WishlistRepository wishlistRepo;
    private final ProductViewRepository viewRepo;

    public EngagementService(ProductRepository productRepo,
                             UserRepository userRepo,
                             ProductLikeRepository likeRepo,
                             WishlistRepository wishlistRepo,
                             ProductViewRepository viewRepo) {
        this.productRepo = productRepo;
        this.userRepo = userRepo;
        this.likeRepo = likeRepo;
        this.wishlistRepo = wishlistRepo;
        this.viewRepo = viewRepo;
    }

    @Transactional
    public Map<String, Object> likeProduct(Long productId, Long userId) {
        Product product = requireLiveProduct(productId);
        User user = userRepo.getReferenceById(userId);
        if (likeRepo.findByProductIdAndUserId(productId, userId).isEmpty()) {
            ProductLike like = new ProductLike();
            like.setProduct(product);
            like.setUser(user);
            likeRepo.save(like);
        }
        return Map.of("liked", true, "likeCount", likeRepo.countByProductId(productId));
    }

    @Transactional
    public Map<String, Object> unlikeProduct(Long productId, Long userId) {
        requireLiveProduct(productId);
        likeRepo.findByProductIdAndUserId(productId, userId).ifPresent(likeRepo::delete);
        return Map.of("liked", false, "likeCount", likeRepo.countByProductId(productId));
    }

    @Transactional
    public Map<String, Object> addToWishlist(Long productId, Long userId) {
        Product product = requireLiveProduct(productId);
        User user = userRepo.getReferenceById(userId);
        if (wishlistRepo.findByProductIdAndUserId(productId, userId).isEmpty()) {
            WishlistItem item = new WishlistItem();
            item.setProduct(product);
            item.setUser(user);
            wishlistRepo.save(item);
        }
        return Map.of("wishlisted", true);
    }

    @Transactional
    public Map<String, Object> removeFromWishlist(Long productId, Long userId) {
        wishlistRepo.findByProductIdAndUserId(productId, userId).ifPresent(wishlistRepo::delete);
        return Map.of("wishlisted", false);
    }

    @Transactional(readOnly = true)
    public List<ProductDto> listWishlist(Long userId) {
        return wishlistRepo.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(WishlistItem::getProduct)
                .filter(p -> p.getStatus() == ProductStatus.LIVE)
                .map(ProductDto::from)
                .toList();
    }

    @Transactional
    public Map<String, Object> recordView(Long productId, Long userId, String viewerKey) {
        Product product = requireLiveProduct(productId);
        ProductView view = new ProductView();
        view.setProduct(product);
        view.setUserId(userId);
        view.setViewerKey(viewerKey);
        viewRepo.save(view);
        return Map.of("viewCount", viewRepo.countByProductId(productId));
    }

    private Product requireLiveProduct(Long productId) {
        Product product = productRepo.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
        if (product.getStatus() != ProductStatus.LIVE) {
            throw new ResourceNotFoundException("Product not found.");
        }
        return product;
    }
}
