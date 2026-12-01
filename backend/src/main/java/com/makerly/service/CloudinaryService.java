package com.makerly.service;

import com.makerly.config.AppProperties;
import com.makerly.dto.upload.CloudinarySignRequest;
import com.makerly.dto.upload.CloudinarySignResponse;
import com.makerly.exception.BadRequestException;
import com.makerly.exception.ConfigurationException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;

/**
 * Generates server-signed Cloudinary upload parameters enforcing format and size limits.
 */
@Service
public class CloudinaryService {

    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024; // 5 MB
    public static final Set<String> ALLOWED_FORMATS = Set.of("jpg", "jpeg", "png", "webp");
    private static final String ALLOWED_FORMATS_STR = "jpg,jpeg,png,webp";
    private static final String FOLDER = "makerly/products";

    private final AppProperties properties;

    public CloudinaryService(AppProperties properties) {
        this.properties = properties;
    }

    public CloudinarySignResponse createSignedUpload(CloudinarySignRequest req) {
        String fmt = req.format().trim().toLowerCase(Locale.ROOT);
        if (fmt.startsWith("image/")) {
            fmt = fmt.substring("image/".length());
        }
        if (!ALLOWED_FORMATS.contains(fmt)) {
            throw new BadRequestException("Unsupported image format. Allowed formats: jpg, png, webp.");
        }
        if (req.fileSizeBytes() > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("File exceeds maximum allowed size of 5 MB.");
        }

        AppProperties.Cloudinary cfg = properties.cloudinary();
        if (cfg == null || isBlank(cfg.cloudName()) || isBlank(cfg.apiKey()) || isBlank(cfg.apiSecret())) {
            throw new ConfigurationException(
                    "Cloudinary configuration is missing. Set CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY, and CLOUDINARY_API_SECRET.");
        }

        long timestamp = Instant.now().getEpochSecond();
        String toSign = "allowed_formats=" + ALLOWED_FORMATS_STR
                + "&folder=" + FOLDER
                + "&timestamp=" + timestamp
                + cfg.apiSecret();
        String signature = sha1Hex(toSign);
        String uploadUrl = "https://api.cloudinary.com/v1_1/" + cfg.cloudName() + "/image/upload";

        return new CloudinarySignResponse(
                cfg.cloudName(),
                cfg.apiKey(),
                timestamp,
                FOLDER,
                ALLOWED_FORMATS_STR,
                MAX_FILE_SIZE_BYTES,
                signature,
                uploadUrl
        );
    }

    private static String sha1Hex(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            return HexFormat.of().formatHex(md.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 unavailable", e);
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
