package com.makerly.controller;

import com.makerly.dto.feed.FeedResponseDto;
import com.makerly.security.SecurityUtils;
import com.makerly.service.FeedRankingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class FeedController {

    private final FeedRankingService feedRankingService;

    public FeedController(FeedRankingService feedRankingService) {
        this.feedRankingService = feedRankingService;
    }

    @GetMapping("/feed")
    public ResponseEntity<FeedResponseDto> feed(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(feedRankingService.getFeed(
                categoryId, q, cursor, limit, SecurityUtils.currentUserIdOrNull()));
    }

    @GetMapping("/products/search")
    public ResponseEntity<FeedResponseDto> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(feedRankingService.getFeed(
                categoryId, q, cursor, limit, SecurityUtils.currentUserIdOrNull()));
    }

    @GetMapping("/public/ranking-info")
    public ResponseEntity<Map<String, Object>> rankingInfo() {
        return ResponseEntity.ok(Map.of(
                "formula", "0.40 * sales + 0.25 * rating + 0.15 * likes + 0.20 * freshness",
                "freshnessDecayDays", 10,
                "newProductsRule", "At least 30% of every feed page features products younger than 14 days when available.",
                "pagination", "cursor"
        ));
    }
}
