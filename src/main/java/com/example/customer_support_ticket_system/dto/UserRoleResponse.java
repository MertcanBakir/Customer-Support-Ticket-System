package com.example.customer_support_ticket_system.dto;

import com.example.customer_support_ticket_system.model.Role;

public record UserRoleResponse(
        Long id,
        String email,
        Role role
) {}
