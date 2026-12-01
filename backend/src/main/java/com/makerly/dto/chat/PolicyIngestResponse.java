package com.makerly.dto.chat;

import java.util.List;

public record PolicyIngestResponse(
        int filesProcessed,
        int chunksIndexed,
        List<String> files
) {}
