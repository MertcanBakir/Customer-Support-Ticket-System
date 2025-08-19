package com.example.customer_support_ticket_system.service;

import com.example.customer_support_ticket_system.dto.AdminStatsResponse;
import com.example.customer_support_ticket_system.model.Role;
import com.example.customer_support_ticket_system.model.Ticket;
import com.example.customer_support_ticket_system.model.User;
import com.example.customer_support_ticket_system.repository.TicketRepo;
import com.example.customer_support_ticket_system.util.NotFoundException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.EnumSet;
import java.util.List;

@Service
public class TicketService {

    final TicketRepo ticketRepo;
    final UserService userService;


    public TicketService(TicketRepo ticketRepo, UserService userService) {
        this.ticketRepo = ticketRepo;
        this.userService = userService;
    }

    @Transactional
    public Ticket addTicket(Ticket ticket) {
        // 1) Token’dan gelen email
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) {
            throw new IllegalStateException("User not authenticated");
        }
        String email = auth.getName(); // token’dan geldi

        // 2) Email → User
        User creator = userService.getByEmailOrThrow(email);

        // 3) Ticket bilgilerini set et
        ticket.setCreatedBy(creator);
        if (ticket.getStatus() == null) {
            ticket.setStatus(Ticket.Status.OPEN);
        }

        return ticketRepo.save(ticket);
    }

    @Transactional(readOnly = true)
    public List<Ticket> getTicketsForCurrentUser() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) {
            throw new IllegalStateException("User not authenticated");
        }
        String email = auth.getName();

        User user = userService.getByEmailOrThrow(email);

        if (user.getRole() == Role.USER) {
            return ticketRepo.findByCreatedByEmail(email);
        } else if (user.getRole() == Role.AGENT) {
            return ticketRepo.findByAssignedToEmail(email);
        } else {
            // Admin vs için boş veya hepsi
            return List.of();
        }
    }

    @Transactional
    public Ticket assignAgent(Long ticketId, Long agentId) {
        Ticket ticket = ticketRepo.findById(ticketId)
                .orElseThrow(() -> new NotFoundException("Ticket not found: " + ticketId));

        if (ticket.getAssignedTo() != null && !ticket.getAssignedTo().getId().equals(agentId)) {
            throw new IllegalStateException("Ticket already assigned to: " + ticket.getAssignedTo().getEmail());
        }

        User agent = userService.getUserById(agentId);
        if (agent.getRole() != Role.AGENT) {
            throw new IllegalArgumentException("Selected user is not an AGENT: " + agent.getEmail());
        }


        ticket.setAssignedTo(agent);

        if (ticket.getStatus() == Ticket.Status.OPEN) {
            ticket.setStatus(Ticket.Status.IN_PROGRESS);
        }

        return ticketRepo.save(ticket);
    }

    @Transactional(readOnly = true)
    public long countActiveTicketsForAgent(Long agentId) {
        var activeStatuses = EnumSet.of(Ticket.Status.OPEN, Ticket.Status.IN_PROGRESS);
        return ticketRepo.countByAssignedToIdAndStatusIn(agentId, activeStatuses);
    }

    @Transactional(readOnly = true)
    public long countFreeAgents() {
        List<User> agents = userService.findAllAgents();
        if (agents.isEmpty()) return 0L;

        long free = 0L;
        for (User agent : agents) {
            if (countActiveTicketsForAgent(agent.getId()) == 0) free++;
        }
        return free;
    }


    @Transactional(readOnly = true)
    public AdminStatsResponse getStats() {
        long totalTickets = ticketRepo.count();
        long open = ticketRepo.findAll().stream().filter(t -> t.getStatus() == Ticket.Status.OPEN).count();
        long inProgress = ticketRepo.findAll().stream().filter(t -> t.getStatus() == Ticket.Status.IN_PROGRESS).count();
        long closed = ticketRepo.findAll().stream().filter(t -> t.getStatus() == Ticket.Status.CLOSED).count();

        long totalUsers = userService.countAllUsers();
        long totalAgents = userService.countByRole(Role.AGENT);
        long freeAgents = countFreeAgents();

        return new AdminStatsResponse(totalTickets, open, inProgress, closed, totalUsers, totalAgents, freeAgents);
    }




}
