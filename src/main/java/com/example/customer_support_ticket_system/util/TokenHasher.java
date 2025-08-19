// src/main/java/com/example/customer_support_ticket_system/util/TokenHasher.java
package com.example.customer_support_ticket_system.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public final class TokenHasher {
    private TokenHasher() {}

    public static String sha256Hex(String token) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(token.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(d.length * 2);
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}