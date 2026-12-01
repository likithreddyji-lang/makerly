package com.makerly.dto.feed;

import java.util.List;

public record FeedResponseDto(
        List<FeedItemDto> items,
        String nextCursor,
        boolean hasMore
) {}
