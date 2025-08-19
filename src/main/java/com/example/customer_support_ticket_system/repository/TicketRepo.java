package com.example.customer_support_ticket_system.repository;

import com.example.customer_support_ticket_system.model.Ticket;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TicketRepo extends JpaRepository<Ticket, Long> {

    @EntityGraph(attributePaths = {"createdBy", "assignedTo"})
    Optional<Ticket> findById(Long id);

    @EntityGraph(attributePaths = {"createdBy", "assignedTo"})
    List<Ticket> findByCreatedByEmail(String email);

    @EntityGraph(attributePaths = {"createdBy", "assignedTo"})
    List<Ticket> findByAssignedToEmail(String email);

    long countByStatus(Ticket.Status status);

    long countByAssignedToIdAndStatusIn(Long assignedToId, Collection<Ticket.Status> statuses);


}