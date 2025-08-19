package com.example.customer_support_ticket_system.config;

import com.example.customer_support_ticket_system.service.RefreshTokenService;
import com.example.customer_support_ticket_system.util.CookieUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwt;
    private final UserDetailsService userDetailsService;
    private final RefreshTokenService refreshService;
    private final CookieProperties cookieProperties;

    public JwtAuthFilter(JwtUtil jwt,  UserDetailsService userDetailsService, RefreshTokenService refreshService, CookieProperties cookieProperties) {
        this.jwt = jwt;
        this.userDetailsService = userDetailsService;
        this.refreshService = refreshService;
        this.cookieProperties = cookieProperties;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        // 1) Bearer access token varsa doğrula
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String access = authHeader.substring(7);
            String username = jwt.validateAccessToken(access);
            if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                var userDetails = userDetailsService.loadUserByUsername(username);
                var authToken = new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities());
                SecurityContextHolder.getContext().setAuthentication(authToken);
                chain.doFilter(request, response);
                return;
            }
        }

        // 2) Access yok/expired → refresh cookie ile sessiz yenileme
        String refreshCookie = CookieUtil.readCookie(request, "refreshToken");
        if (refreshCookie != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            String subject = jwt.validateRefreshToken(refreshCookie);
            if (subject != null) {
                try {
                    var oldRt = refreshService.verifyUsable(refreshCookie);

                    String newAccess = jwt.generateAccessToken(subject);
                    String newRefresh = jwt.generateRefreshToken(subject);
                    refreshService.rotate(oldRt, newRefresh, Instant.now().plus(7, ChronoUnit.DAYS));

                    // Cookie’leri güncelle
                    response.addHeader("Set-Cookie",
                            CookieUtil.httpOnlyCookie("accessToken", newAccess, 5 * 60, cookieProperties.isSecure()).toString());
                    response.addHeader("Set-Cookie",
                            CookieUtil.httpOnlyCookie("refreshToken", newRefresh, 7L * 24 * 60 * 60, cookieProperties.isSecure()).toString());

                    // SecurityContext’i doldur
                    var userDetails = userDetailsService.loadUserByUsername(subject);
                    var authToken = new UsernamePasswordAuthenticationToken(
                            userDetails, null, userDetails.getAuthorities());
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                } catch (Exception ignored) {
                    // geçersiz/expire/revoked refresh — sessizce devam
                }
            }
        }

        chain.doFilter(request, response);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        // Refresh endpoint’i dahil: controller doğrudan cookie’yi okuyacak
        return path.equals("/ping")
                || path.equals("/users/login")
                || path.equals("/users/create")
                || path.equals("/users/refresh")
                || "OPTIONS".equalsIgnoreCase(request.getMethod());
    }
}