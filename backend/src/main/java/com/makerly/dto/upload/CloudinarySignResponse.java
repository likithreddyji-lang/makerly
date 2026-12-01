package com.makerly.dto.upload;

public record CloudinarySignResponse(
        String cloudName,
        String apiKey,
        long timestamp,
        String folder,
        String allowedFormats,
        long maxFileSizeBytes,
        String signature,
        String uploadUrl
) {}
