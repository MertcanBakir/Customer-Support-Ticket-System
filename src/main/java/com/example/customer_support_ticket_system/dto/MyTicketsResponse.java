// src/main/java/com/example/customer_support_ticket_system/dto/ticket/MyTicketsResponse.java
package com.example.customer_support_ticket_system.dto;

import java.util.List;

public record MyTicketsResponse(
        List<TicketListItem> items,
        int count
) {}