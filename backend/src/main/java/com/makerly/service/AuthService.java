package com.makerly.service;

import com.makerly.config.AppProperties;
import com.makerly.dto.auth.AuthResponse;
import com.makerly.dto.auth.ChangePasswordRequest;
import com.makerly.dto.auth.LoginRequest;
import com.makerly.dto.auth.RegisterRequest;
import com.makerly.dto.auth.UserDto;
import com.makerly.entity.RefreshToken;
import com.makerly.entity.Role;
import com.makerly.entity.User;
import com.makerly.entity.UserStatus;
import com.makerly.exception.BadRequestException;
import com.makerly.exception.ConflictException;
import com.makerly.exception.RateLimitExceededException;
import com.makerly.exception.ResourceNotFoundException;
import com.makerly.exception.UnauthorizedException;
import com.makerly.repository.RefreshTokenRepository;
import com.makerly.repository.UserRepository;
import com.makerly.security.JwtService;
import com.makerly.security.SlidingWindowRateLimiter;
import org.springframework.http.ResponseCookie;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class AuthService {

    public static final String REFRESH_COOKIE_NAME = "makerly_refresh";
    private static final int MAX_LOGIN_ATTEMPTS_PER_MIN = 10;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final SlidingWindowRateLimiter rateLimiter;
    private final AppProperties properties;

    public AuthService(UserRepository userRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       SlidingWindowRateLimiter rateLimiter,
                       AppProperties properties) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.rateLimiter = rateLimiter;
        this.properties = properties;
    }

    public record AuthResult(AuthResponse response, ResponseCookie refreshCookie) {}

    @Transactional
    public AuthResult register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists.");
        }
        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setPhone(req.phone() != null && !req.phone().isBlank() ? req.phone().trim() : null);
        user.setRole(Role.BUYER);
        user.setStatus(UserStatus.ACTIVE);
        user = userRepository.save(user);
        return issueTokens(user);
    }

    @Transactional
    public AuthResult login(LoginRequest req, String clientIp) {
        String email = req.email().trim().toLowerCase();
        String rateKey = "login:" + (clientIp != null ? clientIp : "unknown") + ":" + email;
        if (!rateLimiter.tryConsume(rateKey, MAX_LOGIN_ATTEMPTS_PER_MIN, Duration.ofMinutes(1))) {
            throw new RateLimitExceededException("Too many login attempts. Please try again in a minute.");
        }

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password."));

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password.");
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new UnauthorizedException("Your account is suspended. Please contact support.");
        }
        rateLimiter.reset(rateKey);
        return issueTokens(user);
    }

    @Transactional
    public AuthResult refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new UnauthorizedException("Refresh token is missing.");
        }
        String hash = sha256Hex(rawRefreshToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token."));

        if (existing.isRevoked() || existing.getExpiresAt().isBefore(Instant.now())) {
            throw new UnauthorizedException("Refresh token has expired or been revoked.");
        }
        User user = existing.getUser();
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new UnauthorizedException("Account is not active.");
        }

        existing.setRevoked(true);
        refreshTokenRepository.save(existing);
        return issueTokens(user);
    }

    @Transactional
    public ResponseCookie logout(String rawRefreshToken) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            refreshTokenRepository.findByTokenHash(sha256Hex(rawRefreshToken))
                    .ifPresent(rt -> {
                        rt.setRevoked(true);
                        refreshTokenRepository.save(rt);
                    });
        }
        return buildCookie("", Duration.ZERO);
    }

    @Transactional(readOnly = true)
    public UserDto getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        return UserDto.from(user);
    }

    @Transactional
    public ResponseCookie changePassword(Long userId, ChangePasswordRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        if (req.newPassword().equals(req.currentPassword())) {
            throw new BadRequestException("New password must be different from your current password.");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
        refreshTokenRepository.revokeAllActiveForUser(user.getId());
        return issueTokens(user).refreshCookie();
    }

    private AuthResult issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String rawRefresh = generateOpaqueToken();
        long refreshMs = properties.jwt().refreshExpirationMs();

        RefreshToken rt = new RefreshToken();
        rt.setUser(user);
        rt.setTokenHash(sha256Hex(rawRefresh));
        rt.setExpiresAt(Instant.now().plusMillis(refreshMs));
        rt.setRevoked(false);
        refreshTokenRepository.save(rt);

        ResponseCookie cookie = buildCookie(rawRefresh, Duration.ofMillis(refreshMs));
        AuthResponse body = new AuthResponse(accessToken, "Bearer", jwtService.getAccessExpirationSeconds(), UserDto.from(user));
        return new AuthResult(body, cookie);
    }

    private ResponseCookie buildCookie(String value, Duration maxAge) {
        boolean secure = properties.cookie() != null && properties.cookie().secure();
        return ResponseCookie.from(REFRESH_COOKIE_NAME, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite(secure ? "None" : "Lax")
                .path("/api/auth")
                .maxAge(maxAge)
                .build();
    }

    private static String generateOpaqueToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String sha256Hex(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
