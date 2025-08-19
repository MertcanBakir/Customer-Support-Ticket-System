// src/main/java/com/example/customer_support_ticket_system/dto/ticket/TicketListItem.java
package com.example.customer_support_ticket_system.dto;

import com.example.customer_support_ticket_system.model.Ticket;

import java.time.Instant;

public record TicketListItem(
        Long id,
        String title,
        Ticket.Status status,
        Instant createdAt,
        Instant updatedAt,
        String createdByEmail,
        String assignedToEmail
) {}