// src/main/java/com/example/customer_support_ticket_system/config/JwtUtil.java
package com.example.customer_support_ticket_system.config;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Base64;
import java.util.Date;

@Component
public class JwtUtil {

    private final Key accessKey;
    private final Key refreshKey;
    private final long accessTokenExpirationMs;
    private final long refreshTokenExpirationMs;

    public JwtUtil(
            @Value("${app.jwt.access.secret}") String accessSecret,
            @Value("${app.jwt.refresh.secret}") String refreshSecret,
            @Value("${app.jwt.access.expires-min}") long accessExpiresMin,
            @Value("${app.jwt.refresh.expires-days}") long refreshExpiresDays
    ) {
        this.accessKey = Keys.hmacShaKeyFor(Base64.getDecoder().decode(accessSecret));
        this.refreshKey = Keys.hmacShaKeyFor(Base64.getDecoder().decode(refreshSecret));
        this.accessTokenExpirationMs = accessExpiresMin * 60 * 1000;
        this.refreshTokenExpirationMs = refreshExpiresDays * 24 * 60 * 60 * 1000;
    }

    public String generateAccessToken(String username) {
        return Jwts.builder()
                .setSubject(username)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + accessTokenExpirationMs))
                .signWith(accessKey, SignatureAlgorithm.HS256)
                .compact();
    }

    public String generateRefreshToken(String username) {
        return Jwts.builder()
                .setSubject(username)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + refreshTokenExpirationMs))
                .signWith(refreshKey, SignatureAlgorithm.HS256)
                .compact();
    }

    public String validateAccessToken(String token) {
        try {
            return Jwts.parserBuilder().setSigningKey(accessKey).build()
                    .parseClaimsJws(token).getBody().getSubject();
        } catch (JwtException e) {
            return null;
        }
    }

    public String validateRefreshToken(String token) {
        try {
            return Jwts.parserBuilder().setSigningKey(refreshKey).build()
                    .parseClaimsJws(token).getBody().getSubject();
        } catch (JwtException e) {
            return null;
        }
    }

    public long getRefreshTokenExpirationMs() {
        return refreshTokenExpirationMs;
    }
}