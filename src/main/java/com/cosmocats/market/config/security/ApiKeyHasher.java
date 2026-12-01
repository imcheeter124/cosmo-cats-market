package com.cosmocats.market.config.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * API keys are compared by their SHA-256 hash, so the configuration never contains the keys themselves.
 */
public final class ApiKeyHasher {

    private ApiKeyHasher() {
    }

    public static String sha256Hex(String value) {
        return digestHex("SHA-256", value);
    }

    static String digestHex(String algorithm, String value) {
        try {
            byte[] hash = MessageDigest.getInstance(algorithm).digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(algorithm + " is not available", e);
        }
    }

    /**
     * Constant-time comparison: the time it takes doesn't tell an attacker how many characters matched.
     */
    public static boolean matches(String rawKey, String expectedHash) {
        return MessageDigest.isEqual(
                sha256Hex(rawKey).getBytes(StandardCharsets.UTF_8),
                expectedHash.toLowerCase().getBytes(StandardCharsets.UTF_8));
    }
}
