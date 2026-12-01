package com.makerly.service;

import com.makerly.config.AppProperties;
import com.makerly.exception.ConfigurationException;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Verifies Razorpay checkout and webhook HMAC-SHA256 signatures in constant time.
 */
@Component
public class RazorpaySignatureVerifier {

    private final AppProperties properties;

    public RazorpaySignatureVerifier(AppProperties properties) {
        this.properties = properties;
    }

    public boolean verifyPaymentSignature(String razorpayOrderId, String razorpayPaymentId, String signature) {
        String secret = properties.razorpay() != null ? properties.razorpay().keySecret() : null;
        if (secret == null || secret.isBlank()) {
            throw new ConfigurationException("RAZORPAY_KEY_SECRET is missing. Configure it in environment.");
        }
        String payload = razorpayOrderId + "|" + razorpayPaymentId;
        return constantTimeEquals(hmacSha256Hex(payload, secret), signature);
    }

    public boolean verifyWebhookSignature(String rawBody, String signature) {
        String secret = properties.razorpay() != null ? properties.razorpay().webhookSecret() : null;
        if (secret == null || secret.isBlank()) {
            throw new ConfigurationException("RAZORPAY_WEBHOOK_SECRET is missing. Configure it in environment.");
        }
        return constantTimeEquals(hmacSha256Hex(rawBody, secret), signature);
    }

    public static String hmacSha256Hex(String payload, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("HMAC-SHA256 computation failed", e);
        }
    }

    private static boolean constantTimeEquals(String expectedHex, String providedHex) {
        if (expectedHex == null || providedHex == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expectedHex.toLowerCase().getBytes(StandardCharsets.UTF_8),
                providedHex.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }
}
