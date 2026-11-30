package com.Santhosh1802.ProjectManagement.platform.security;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

/**
 * Pure JDK RFC 6238 TOTP (Time-Based One-Time Password) utility for Authenticator apps.
 */
public final class TotpUtil {

    private static final String BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int SECRET_LENGTH = 32;
    private static final long TIME_STEP_SECONDS = 30L;
    private static final int CODE_DIGITS = 6;

    private TotpUtil() {
    }

    public static String generateSecret() {
        StringBuilder sb = new StringBuilder(SECRET_LENGTH);
        for (int i = 0; i < SECRET_LENGTH; i++) {
            sb.append(BASE32_ALPHABET.charAt(SECURE_RANDOM.nextInt(BASE32_ALPHABET.length())));
        }
        return sb.toString();
    }

    public static String buildOtpAuthUri(String email, String secret) {
        String issuer = "DevFlow";
        String encodedAccount = URLEncoder.encode(issuer + ":" + email, StandardCharsets.UTF_8)
                .replace("+", "%20");
        String encodedIssuer = URLEncoder.encode(issuer, StandardCharsets.UTF_8)
                .replace("+", "%20");
        return "otpauth://totp/" + encodedAccount
                + "?secret=" + secret
                + "&issuer=" + encodedIssuer
                + "&algorithm=SHA1&digits=6&period=30";
    }

    public static boolean verifyCode(String base32Secret, String code) {
        if (base32Secret == null || base32Secret.isBlank() || code == null) {
            return false;
        }
        String normalizedCode = code.trim().replaceAll("\\s+", "");
        if (!normalizedCode.matches("^\\d{6}$")) {
            return false;
        }
        long currentBucket = System.currentTimeMillis() / 1000L / TIME_STEP_SECONDS;
        byte[] key = decodeBase32(base32Secret);
        if (key.length == 0) {
            return false;
        }
        for (int offset = -1; offset <= 1; offset++) {
            String candidate = generateCodeForBucket(key, currentBucket + offset);
            if (normalizedCode.equals(candidate)) {
                return true;
            }
        }
        return false;
    }

    public static String generateCurrentCode(String base32Secret) {
        long currentBucket = System.currentTimeMillis() / 1000L / TIME_STEP_SECONDS;
        byte[] key = decodeBase32(base32Secret);
        return generateCodeForBucket(key, currentBucket);
    }

    private static String generateCodeForBucket(byte[] key, long bucket) {
        try {
            byte[] data = ByteBuffer.allocate(8).putLong(bucket).array();
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(data);
            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                    | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8)
                    | (hash[offset + 3] & 0xFF);
            int otp = binary % (int) Math.pow(10, CODE_DIGITS);
            return String.format("%0" + CODE_DIGITS + "d", otp);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to compute TOTP code", e);
        }
    }

    private static byte[] decodeBase32(String input) {
        String clean = input.trim().replace("=", "").replace(" ", "").toUpperCase();
        byte[] out = new byte[clean.length() * 5 / 8];
        int buffer = 0;
        int bitsLeft = 0;
        int index = 0;
        for (int i = 0; i < clean.length(); i++) {
            int val = BASE32_ALPHABET.indexOf(clean.charAt(i));
            if (val < 0) {
                continue;
            }
            buffer = (buffer << 5) | val;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                out[index++] = (byte) ((buffer >> (bitsLeft - 8)) & 0xFF);
                bitsLeft -= 8;
            }
        }
        if (index == out.length) {
            return out;
        }
        byte[] trimmed = new byte[index];
        System.arraycopy(out, 0, trimmed, 0, index);
        return trimmed;
    }
}
