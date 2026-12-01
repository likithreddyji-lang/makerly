package com.makerly.service;

import com.makerly.dto.review.ProductReviewsResponse;
import com.makerly.dto.review.ReviewDto;
import com.makerly.dto.review.ReviewRequest;
import com.makerly.entity.*;
import com.makerly.exception.ConflictException;
import com.makerly.exception.ForbiddenException;
import com.makerly.exception.ResourceNotFoundException;
import com.makerly.repository.OrderItemRepository;
import com.makerly.repository.ProductRepository;
import com.makerly.repository.ReviewRepository;
import com.makerly.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepo;
    private final ProductRepository productRepo;
    private final OrderItemRepository orderItemRepo;
    private final UserRepository userRepo;

    public ReviewService(ReviewRepository reviewRepo,
                         ProductRepository productRepo,
                         OrderItemRepository orderItemRepo,
                         UserRepository userRepo) {
        this.reviewRepo = reviewRepo;
        this.productRepo = productRepo;
        this.orderItemRepo = orderItemRepo;
        this.userRepo = userRepo;
    }

    @Transactional
    public ReviewDto createReview(Long productId, Long buyerId, ReviewRequest req) {
        Product product = productRepo.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));

        if (reviewRepo.findByProductIdAndBuyerId(productId, buyerId).isPresent()) {
            throw new ConflictException("You have already reviewed this product.");
        }

        OrderItem deliveredItem = orderItemRepo
                .findFirstByOrderBuyerIdAndProductIdAndOrderStatus(buyerId, productId, OrderStatus.DELIVERED)
                .orElseThrow(() -> new ForbiddenException("Only buyers who have received this item can leave a review."));

        Review review = new Review();
        review.setProduct(product);
        review.setBuyer(userRepo.getReferenceById(buyerId));
        review.setOrderItem(deliveredItem);
        review.setRating(req.rating());
        review.setComment(req.comment() != null ? req.comment().trim() : null);

        return ReviewDto.from(reviewRepo.save(review));
    }

    @Transactional(readOnly = true)
    public ProductReviewsResponse listProductReviews(Long productId) {
        List<ReviewDto> reviews = reviewRepo.findByProductIdOrderByCreatedAtDesc(productId).stream()
                .map(ReviewDto::from)
                .toList();
        double avg = reviews.isEmpty() ? 0.0
                : Math.round(reviews.stream().mapToInt(ReviewDto::rating).average().orElse(0.0) * 100.0) / 100.0;
        return new ProductReviewsResponse(avg, reviews.size(), reviews);
    }
}
