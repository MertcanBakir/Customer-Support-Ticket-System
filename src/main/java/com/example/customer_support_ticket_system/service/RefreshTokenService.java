// src/main/java/com/example/customer_support_ticket_system/service/RefreshTokenService.java
package com.example.customer_support_ticket_system.service;

import com.example.customer_support_ticket_system.model.RefreshToken;
import com.example.customer_support_ticket_system.model.User;
import com.example.customer_support_ticket_system.repository.RefreshTokenRepo;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepo refreshTokenRepository;

    public RefreshTokenService(RefreshTokenRepo refreshTokenRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Transactional
    public RefreshToken saveRefreshToken(User user, String tokenValue, Instant expiryDate) {
        RefreshToken token = new RefreshToken();
        token.setToken(tokenValue);
        token.setUser(user);
        token.setExpiryDate(expiryDate);
        return refreshTokenRepository.save(token);
    }
    @Transactional
    public RefreshToken verifyUsable(String token) {
        return refreshTokenRepository.findByToken(token)
                .filter(rt -> rt.getExpiryDate().isAfter(Instant.now()))
                .orElseThrow(() -> new RuntimeException("Refresh token geçersiz veya süresi dolmuş"));
    }

    @Transactional
    public void deleteByUser(Long userId) {
        refreshTokenRepository.deleteByUserId(userId);
    }

    @Transactional
    public RefreshToken rotate(RefreshToken oldToken, String newTokenValue, Instant newExpiry) {
        oldToken.setToken(newTokenValue);
        oldToken.setExpiryDate(newExpiry);
        return refreshTokenRepository.save(oldToken);
    }

    @Transactional
    public Optional<User> findUserByRefreshTokenIfValid(String token) {
        return refreshTokenRepository.findByToken(token)
                .filter(rt -> rt.getExpiryDate().isAfter(Instant.now()))
                .map(RefreshToken::getUser);
    }

    @Transactional
    public Optional<RefreshToken> findByToken(String token) {
        return refreshTokenRepository.findByToken(token);
    }

}