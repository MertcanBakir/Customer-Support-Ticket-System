// src/main/java/com/example/customer_support_ticket_system/dto/AdminStatsResponse.java
package com.example.customer_support_ticket_system.dto;

public record AdminStatsResponse(
        long totalTickets,
        long openTickets,
        long inProgressTickets,
        long closedTickets,
        long totalUsers,
        long totalAgents,
        long freeAgents
) {}