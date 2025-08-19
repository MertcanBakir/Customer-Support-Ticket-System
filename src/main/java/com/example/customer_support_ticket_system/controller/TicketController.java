// src/main/java/com/example/customer_support_ticket_system/controller/TicketController.java
package com.example.customer_support_ticket_system.controller;

import com.example.customer_support_ticket_system.dto.*;
import com.example.customer_support_ticket_system.model.Ticket;
import com.example.customer_support_ticket_system.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/tickets")
@PreAuthorize("hasRole('USER')")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping("/create")
    @ResponseStatus(HttpStatus.CREATED)
    public TicketResponse create(@Valid @RequestBody TicketCreateRequest req) {
        Ticket ticket = new Ticket();
        ticket.setTitle(req.title());

        Ticket saved = ticketService.addTicket(ticket);

        return new TicketResponse(
                saved.getId(),
                saved.getTitle(),
                saved.getStatus(),
                saved.getCreatedAt(),
                saved.getUpdatedAt(),
                saved.getCreatedBy().getEmail(),
                saved.getAssignedTo() != null ? saved.getAssignedTo().getEmail() : null
        );
    }

    @GetMapping("/my-tickets")
    @PreAuthorize("hasAnyRole('USER', 'AGENT')")
    public MyTicketsResponse getMyTickets() {
        List<Ticket> tickets = ticketService.getTicketsForCurrentUser();

        var items = tickets.stream()
                .map(t -> new TicketListItem(
                        t.getId(),
                        t.getTitle(),
                        t.getStatus(),
                        t.getCreatedAt(),
                        t.getUpdatedAt(),
                        t.getCreatedBy() != null ? t.getCreatedBy().getEmail() : null,
                        t.getAssignedTo() != null ? t.getAssignedTo().getEmail() : null
                ))
                .toList();

        return new MyTicketsResponse(items, items.size());
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    public TicketResponse assignAgent(@PathVariable Long id,
                                      @Valid @RequestBody AssignAgentRequest req) {
        Ticket t = ticketService.assignAgent(id, req.agentId());
        return new TicketResponse(
                t.getId(),
                t.getTitle(),
                t.getStatus(),
                t.getCreatedAt(),
                t.getUpdatedAt(),
                t.getCreatedBy().getEmail(),
                t.getAssignedTo() != null ? t.getAssignedTo().getEmail() : null
        );
    }


    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public AdminStatsResponse getStats() {
        return ticketService.getStats();
    }
}