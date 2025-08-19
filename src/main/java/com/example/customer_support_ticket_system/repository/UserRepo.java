package com.example.customer_support_ticket_system.repository;

import com.example.customer_support_ticket_system.model.Role;
import com.example.customer_support_ticket_system.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepo extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    List<User> findByRole(Role role);

    long countByRole(Role role);

    List<User> findAllByRole(Role role);

}