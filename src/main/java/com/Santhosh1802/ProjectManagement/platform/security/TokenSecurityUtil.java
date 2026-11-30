package com.Santhosh1802.ProjectManagement.platform.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

public final class TokenSecurityUtil {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int TOKEN_BYTE_LENGTH = 32;

    private TokenSecurityUtil() {
    }

    /**
     * Generates a cryptographically secure, high-entropy 32-byte URL-safe Base64 token.
     */
    public static String generateSecureToken() {
        byte[] bytes = new byte[TOKEN_BYTE_LENGTH];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * Computes the SHA-256 hexadecimal hash of the raw token.
     * Only this hash must be stored in the database.
     */
    public static String hashToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException("Token cannot be null or empty");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    /**
     * Constant-time delay simulation to equalize execution time between
     * existing and non-existing email lookups, mitigating timing side-channels.
     */
    public static void dummyHashDelay() {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] dummyBytes = new byte[32];
            SECURE_RANDOM.nextBytes(dummyBytes);
            for (int i = 0; i < 1000; i++) {
                dummyBytes = digest.digest(dummyBytes);
            }
        } catch (NoSuchAlgorithmException ignored) {
        }
    }
}
