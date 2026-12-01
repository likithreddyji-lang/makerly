package com.makerly.service;

import com.makerly.dto.feed.FeedItemDto;
import com.makerly.dto.feed.FeedResponseDto;
import com.makerly.dto.product.ProductMediaDto;
import com.makerly.entity.Product;
import com.makerly.exception.BadRequestException;
import com.makerly.repository.ProductLikeRepository;
import com.makerly.repository.ProductRepository;
import com.makerly.repository.WishlistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

/**
 * Computes fair product feed ranking:
 *   score = 0.40 * normSales + 0.25 * normRating + 0.15 * normLikes + 0.20 * freshness
 * where freshness = exp(-ageDays / 10.0) and every component is normalized to [0, 1].
 * Enforces that at least 30% of every feed page consists of products younger than 14 days
 * (whenever enough new products exist), using cursor-based pagination.
 */
@Service
public class FeedRankingService {

    private static final int NEW_PRODUCT_DAYS = 14;
    private static final double FRESHNESS_HALF_DECAY_DAYS = 10.0;
    private static final double MIN_NEW_SHARE = 0.30;

    private final ProductRepository productRepo;
    private final ProductSignalProvider signalProvider;
    private final ProductLikeRepository likeRepo;
    private final WishlistRepository wishlistRepo;

    public FeedRankingService(ProductRepository productRepo,
                              ProductSignalProvider signalProvider,
                              ProductLikeRepository likeRepo,
                              WishlistRepository wishlistRepo) {
        this.productRepo = productRepo;
        this.signalProvider = signalProvider;
        this.likeRepo = likeRepo;
        this.wishlistRepo = wishlistRepo;
    }

    private record ScoredProduct(
            Product product,
            ProductSignalProvider.ProductSignals signals,
            boolean isNew,
            double score
    ) {}

    private record CursorOffsets(int newOffset, int oldOffset) {}

    @Transactional(readOnly = true)
    public FeedResponseDto getFeed(Long categoryId, String keyword, String cursor, int limit, Long viewerUserId) {
        int pageSize = Math.max(1, Math.min(limit, 50));
        CursorOffsets offsets = decodeCursor(cursor);

        String normalizedQ = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
        List<Product> liveProducts = productRepo.findLiveForFeed(categoryId, normalizedQ);
        if (liveProducts.isEmpty()) {
            return new FeedResponseDto(List.of(), null, false);
        }

        Map<Long, ProductSignalProvider.ProductSignals> signalsMap = signalProvider.loadAllSignals();
        long maxSales = 0;
        long maxLikes = 0;
        for (Product p : liveProducts) {
            ProductSignalProvider.ProductSignals s = signalsMap.getOrDefault(
                    p.getId(), new ProductSignalProvider.ProductSignals(0, 0, 0, 0.0));
            maxSales = Math.max(maxSales, s.sales());
            maxLikes = Math.max(maxLikes, s.likes());
        }

        Instant now = Instant.now();
        Instant newCutoff = now.minus(Duration.ofDays(NEW_PRODUCT_DAYS));

        List<ScoredProduct> newPool = new ArrayList<>();
        List<ScoredProduct> oldPool = new ArrayList<>();

        for (Product p : liveProducts) {
            ProductSignalProvider.ProductSignals s = signalsMap.getOrDefault(
                    p.getId(), new ProductSignalProvider.ProductSignals(0, 0, 0, 0.0));
            double normSales = maxSales > 0 ? (double) s.sales() / maxSales : 0.0;
            double normRating = Math.max(0.0, Math.min(1.0, s.averageRating() / 5.0));
            double normLikes = maxLikes > 0 ? (double) s.likes() / maxLikes : 0.0;
            double ageDays = Math.max(0.0, Duration.between(p.getCreatedAt(), now).toHours() / 24.0);
            double freshness = Math.exp(-ageDays / FRESHNESS_HALF_DECAY_DAYS);

            double score = 0.40 * normSales + 0.25 * normRating + 0.15 * normLikes + 0.20 * freshness;
            boolean isNew = !p.getCreatedAt().isBefore(newCutoff);

            ScoredProduct sp = new ScoredProduct(p, s, isNew, score);
            if (isNew) {
                newPool.add(sp);
            } else {
                oldPool.add(sp);
            }
        }

        Comparator<ScoredProduct> byScoreDesc = Comparator
                .comparingDouble(ScoredProduct::score).reversed()
                .thenComparing((ScoredProduct sp) -> sp.product().getId(), Comparator.reverseOrder());
        newPool.sort(byScoreDesc);
        oldPool.sort(byScoreDesc);

        int nIdx = Math.min(offsets.newOffset(), newPool.size());
        int oIdx = Math.min(offsets.oldOffset(), oldPool.size());

        int requiredNew = (int) Math.ceil(pageSize * MIN_NEW_SHARE);
        int takeNewMin = Math.min(requiredNew, newPool.size() - nIdx);

        List<ScoredProduct> chosenNew = new ArrayList<>();
        for (int i = 0; i < takeNewMin; i++) {
            chosenNew.add(newPool.get(nIdx++));
        }

        // Fill remaining slots by highest score across remaining new and established pools
        List<ScoredProduct> chosenRest = new ArrayList<>();
        int remainingSlots = pageSize - chosenNew.size();
        while (remainingSlots > 0 && (nIdx < newPool.size() || oIdx < oldPool.size())) {
            boolean pickNew;
            if (nIdx >= newPool.size()) {
                pickNew = false;
            } else if (oIdx >= oldPool.size()) {
                pickNew = true;
            } else {
                pickNew = byScoreDesc.compare(newPool.get(nIdx), oldPool.get(oIdx)) <= 0;
            }
            if (pickNew) {
                chosenRest.add(newPool.get(nIdx++));
            } else {
                chosenRest.add(oldPool.get(oIdx++));
            }
            remainingSlots--;
        }

        // Combine and sort the page by score descending (keeping guaranteed new items integrated fairly)
        List<ScoredProduct> pageItems = new ArrayList<>(chosenNew.size() + chosenRest.size());
        pageItems.addAll(chosenNew);
        pageItems.addAll(chosenRest);
        pageItems.sort(byScoreDesc);

        Set<Long> likedIds = viewerUserId != null ? likeRepo.findLikedProductIdsByUserId(viewerUserId) : Set.of();
        Set<Long> wishIds = viewerUserId != null ? wishlistRepo.findWishlistedProductIdsByUserId(viewerUserId) : Set.of();

        List<FeedItemDto> dtos = pageItems.stream()
                .map(sp -> toDto(sp, likedIds, wishIds))
                .toList();

        boolean hasMore = nIdx < newPool.size() || oIdx < oldPool.size();
        String nextCursor = hasMore ? encodeCursor(nIdx, oIdx) : null;
        return new FeedResponseDto(dtos, nextCursor, hasMore);
    }

    @Transactional(readOnly = true)
    public List<FeedItemDto> getTopRankedProducts(int limit, Long viewerUserId) {
        return getFeed(null, null, null, limit, viewerUserId).items();
    }

    private FeedItemDto toDto(ScoredProduct sp, Set<Long> likedIds, Set<Long> wishIds) {
        Product p = sp.product();
        return new FeedItemDto(
                p.getId(),
                p.getTitle(),
                p.getDescription(),
                p.getPricePaise(),
                p.getStock(),
                p.getCategory().getId(),
                p.getCategory().getName(),
                p.getSeller().getId(),
                p.getSeller().getBusinessName(),
                p.getSeller().isVerified(),
                p.isReturnable(),
                p.getReturnWindowDays(),
                p.getMedia().stream().map(ProductMediaDto::from).toList(),
                sp.signals().likes(),
                sp.signals().views(),
                sp.signals().sales(),
                Math.round(sp.signals().averageRating() * 100.0) / 100.0,
                likedIds.contains(p.getId()),
                wishIds.contains(p.getId()),
                sp.isNew(),
                Math.round(sp.score() * 10000.0) / 10000.0,
                p.getCreatedAt()
        );
    }

    private static String encodeCursor(int newOffset, int oldOffset) {
        String raw = newOffset + ":" + oldOffset;
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    private static CursorOffsets decodeCursor(String cursor) {
        if (cursor == null || cursor.isBlank()) {
            return new CursorOffsets(0, 0);
        }
        try {
            String raw = new String(Base64.getUrlDecoder().decode(cursor.trim()), StandardCharsets.UTF_8);
            String[] parts = raw.split(":");
            if (parts.length != 2) {
                throw new BadRequestException("Invalid feed cursor.");
            }
            int n = Integer.parseInt(parts[0]);
            int o = Integer.parseInt(parts[1]);
            if (n < 0 || o < 0) {
                throw new BadRequestException("Invalid feed cursor.");
            }
            return new CursorOffsets(n, o);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid feed cursor.");
        }
    }
}
