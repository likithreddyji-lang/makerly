package com.makerly.service.chat;

import com.makerly.dto.category.CategoryDto;
import com.makerly.dto.feed.FeedItemDto;
import com.makerly.entity.Product;
import com.makerly.entity.ProductStatus;
import com.makerly.repository.ProductRepository;
import com.makerly.service.CategoryService;
import com.makerly.service.FeedRankingService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Live MySQL-backed tools exposed to the Makerly AI chatbot.
 */
@Component
public class MakerlyChatTools {

    public record CategorySummary(Long id, String name, String description, boolean defaultReturnable, int defaultReturnDays) {}

    public record TopProductSummary(Long id, String title, String category, String sellerName, boolean sellerVerified,
                                    long priceRupees, int stock, double averageRating) {}

    public record ProductReturnRuleSummary(Long productId, String title, boolean returnable,
                                           int returnWindowDays, String returnConditions) {}

    private final CategoryService categoryService;
    private final FeedRankingService feedRankingService;
    private final ProductRepository productRepository;

    public MakerlyChatTools(CategoryService categoryService,
                            FeedRankingService feedRankingService,
                            ProductRepository productRepository) {
        this.categoryService = categoryService;
        this.feedRankingService = feedRankingService;
        this.productRepository = productRepository;
    }

    @Tool(description = "List all active product types and categories currently available on Makerly from MySQL.")
    public List<CategorySummary> listCategories() {
        List<CategoryDto> cats = categoryService.listActiveCategories();
        return cats.stream()
                .map(c -> new CategorySummary(
                        c.id(), c.name(), c.description(), c.defaultReturnable(), c.defaultReturnDays()))
                .toList();
    }

    @Tool(description = "Get top ranked live products on Makerly from MySQL with live price, stock, and rating.")
    public List<TopProductSummary> getTopProducts(
            @ToolParam(description = "Maximum number of top products to return (1 to 10)") int limit) {
        int safeLimit = Math.max(1, Math.min(limit <= 0 ? 5 : limit, 10));
        List<FeedItemDto> items = feedRankingService.getTopRankedProducts(safeLimit, null);
        return items.stream()
                .map(i -> new TopProductSummary(
                        i.id(),
                        i.title(),
                        i.categoryName(),
                        i.sellerName(),
                        i.sellerVerified(),
                        i.pricePaise() / 100,
                        i.stock(),
                        i.averageRating()))
                .toList();
    }

    @Tool(description = "Look up the exact return rule (returnable, returnWindowDays, returnConditions) for a specific product directly from MySQL. Never answer return days from policy text or memory.")
    public List<ProductReturnRuleSummary> getProductReturnRule(
            @ToolParam(description = "Product ID (digits) or product title keywords") String productQuery) {
        if (productQuery == null || productQuery.isBlank()) {
            return List.of();
        }
        String trimmed = productQuery.trim();
        if (trimmed.matches("\\d+")) {
            Long id = Long.parseLong(trimmed);
            return productRepository.findById(id)
                    .filter(p -> p.getStatus() == ProductStatus.LIVE)
                    .map(p -> List.of(toReturnSummary(p)))
                    .orElse(List.of());
        }
        List<Product> matches = productRepository.findLiveForFeed(null, trimmed);
        if (matches.isEmpty() && trimmed.contains(" ")) {
            for (String token : trimmed.split("\\s+")) {
                if (token.length() >= 4) {
                    matches = productRepository.findLiveForFeed(null, token);
                    if (!matches.isEmpty()) {
                        break;
                    }
                }
            }
        }
        return matches.stream()
                .limit(5)
                .map(MakerlyChatTools::toReturnSummary)
                .toList();
    }

    private static ProductReturnRuleSummary toReturnSummary(Product p) {
        return new ProductReturnRuleSummary(
                p.getId(),
                p.getTitle(),
                p.isReturnable(),
                p.getReturnWindowDays(),
                p.getReturnConditions()
        );
    }
}
