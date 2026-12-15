package com.reportportal.auth;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.HexFormat;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Shared password encoding and verification; no framework dependencies. */
public final class PasswordHasher {
    private static final int ITERATIONS = 600_000;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final HexFormat HEX = HexFormat.of();

    private PasswordHasher() {}

    public static String hash(char[] password) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        byte[] digest = derive(password, salt, ITERATIONS);
        try {
            return ITERATIONS + ":" + HEX.formatHex(salt) + ":" + HEX.formatHex(digest);
        } finally {
            Arrays.fill(digest, (byte) 0);
        }
    }

    public static boolean verify(char[] password, String encoded) {
        if (password == null || encoded == null ||
                !encoded.matches("600000:[0-9a-f]{32}:[0-9a-f]{64}")) return false;
        String[] parts = encoded.split(":");
        byte[] actual = derive(password, HEX.parseHex(parts[1]), ITERATIONS);
        try {
            return MessageDigest.isEqual(actual, HEX.parseHex(parts[2]));
        } finally {
            Arrays.fill(actual, (byte) 0);
        }
    }

    private static byte[] derive(char[] password, byte[] salt, int rounds) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, rounds, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Password hashing unavailable", e);
        } finally {
            spec.clearPassword();
        }
    }
}
