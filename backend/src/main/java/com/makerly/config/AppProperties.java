package com.makerly.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Strongly-typed application properties bound from environment variables.
 */
@ConfigurationProperties(prefix = "makerly")
public record AppProperties(
        Jwt jwt,
        Cookie cookie,
        Cors cors,
        Cloudinary cloudinary,
        Razorpay razorpay,
        Mail mail,
        Support support,
        Ai ai,
        Policies policies,
        AdminSeed adminSeed
) {
    public record Jwt(String secret, long accessExpirationMs, long refreshExpirationMs) {}

    public record Cookie(boolean secure) {}

    public record Cors(List<String> allowedOrigins) {}

    public record Cloudinary(String cloudName, String apiKey, String apiSecret) {}

    public record Razorpay(String keyId, String keySecret, String webhookSecret) {}

    public record Mail(String from, boolean enabled) {}

    public record Support(String email, String phone) {}

    public record Ai(String geminiApiKey, double similarityThreshold) {}

    public record Policies(String dir) {}

    public record AdminSeed(String email, String password) {}
}
