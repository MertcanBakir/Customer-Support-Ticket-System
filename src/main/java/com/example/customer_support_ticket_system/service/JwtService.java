package com.example.customer_support_ticket_system.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Map;
import java.util.function.Function;

@Service
public class JwtService {

    private final SecretKey accessKey;
    private final SecretKey refreshKey;
    private final long accessMinutes;
    private final long refreshDays;

    public JwtService(
            @Value("${app.jwt.access.secret}") String accessSecretBase64,
            @Value("${app.jwt.refresh.secret}") String refreshSecretBase64,
            @Value("${app.jwt.access.expires-min}") long accessMinutes,
            @Value("${app.jwt.refresh.expires-days}") long refreshDays
    ) {
        // Base64 decode -> güvenli anahtar üretimi
        this.accessKey  = Keys.hmacShaKeyFor(Decoders.BASE64.decode(accessSecretBase64));
        this.refreshKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(refreshSecretBase64));
        this.accessMinutes = accessMinutes;
        this.refreshDays   = refreshDays;
    }

    public String generateAccessToken(String username, Map<String, Object> claims) {
        return build(username, claims, Instant.now().plus(accessMinutes, ChronoUnit.MINUTES), accessKey);
    }

    public String generateRefreshToken(String username) {
        // refresh ile ayırmak için tip claim’i
        return build(username, Map.of("typ", "refresh"),
                Instant.now().plus(refreshDays, ChronoUnit.DAYS), refreshKey);
    }

    public boolean isAccessTokenValid(String token, String username) {
        return username.equals(extractUsername(token, true)) && !isExpired(token, true);
    }

    public boolean isRefreshTokenValid(String token, String username) {
        return username.equals(extractUsername(token, false)) && !isExpired(token, false)
                && "refresh".equals(extractClaim(token, false, c -> (String) c.get("typ")));
    }

    public String extractUsername(String token, boolean access) {
        return extractClaim(token, access, Claims::getSubject);
    }

    public <T> T extractClaim(String token, boolean access, Function<Claims, T> resolver) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(access ? accessKey : refreshKey)
                .setAllowedClockSkewSeconds(60)  // 1 dk saat farkı toleransı
                .build()
                .parseClaimsJws(token)
                .getBody();
        return resolver.apply(claims);
    }

    private boolean isExpired(String token, boolean access) {
        Date exp = extractClaim(token, access, Claims::getExpiration);
        return exp.before(new Date());
    }

    private String build(String username, Map<String, Object> claims, Instant exp, SecretKey key) {
        return Jwts.builder()
                .setSubject(username)
                .addClaims(claims)
                .setIssuedAt(new Date())
                .setExpiration(Date.from(exp))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }
}