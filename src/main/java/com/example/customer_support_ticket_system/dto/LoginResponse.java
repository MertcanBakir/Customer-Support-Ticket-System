
package com.example.customer_support_ticket_system.dto;

public record LoginResponse(
        String accessToken,
        String refreshToken
) {}