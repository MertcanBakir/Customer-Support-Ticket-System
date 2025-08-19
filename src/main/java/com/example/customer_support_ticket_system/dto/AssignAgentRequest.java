// src/main/java/.../dto/AssignAgentRequest.java
package com.example.customer_support_ticket_system.dto;

import jakarta.validation.constraints.NotNull;

public record AssignAgentRequest(
        @NotNull Long agentId
) {}