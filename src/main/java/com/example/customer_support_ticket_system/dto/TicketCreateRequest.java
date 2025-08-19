// src/main/java/com/example/customer_support_ticket_system/dto/TicketCreateRequest.java
package com.example.customer_support_ticket_system.dto;

import jakarta.validation.constraints.NotBlank;

public record TicketCreateRequest(
        @NotBlank String title
) {}