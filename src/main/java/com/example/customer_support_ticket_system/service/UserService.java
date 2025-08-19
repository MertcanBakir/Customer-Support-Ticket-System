package com.example.customer_support_ticket_system.service;

import com.example.customer_support_ticket_system.model.Role;
import com.example.customer_support_ticket_system.model.User;
import com.example.customer_support_ticket_system.repository.TicketRepo;
import com.example.customer_support_ticket_system.repository.UserRepo;
import com.example.customer_support_ticket_system.util.NotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final UserRepo userRepo;

    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepo userRepo, PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User addUser(User user) {
        String email = user.getEmail() != null ? user.getEmail().trim().toLowerCase() : null;
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required");
        }

        if (userRepo.findByEmail(email).isPresent()) {
            throw new DataIntegrityViolationException("Email already registered: " + email);
        }

        user.setRole(determineRoleFromEmail(email));

        String raw = user.getPassword();
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Password is required");
        }
        user.setPassword(passwordEncoder.encode(raw));
        user.setEmail(email);

        return userRepo.save(user);
    }

    private Role determineRoleFromEmail(String email) {
        if (email.endsWith("@admin.com")) return Role.ADMIN;
        if (email.endsWith("@agent.com")) return Role.AGENT;
        return Role.USER;
    }

    public User authenticate(String email, String rawPassword) {
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));

        if (!passwordEncoder.matches(rawPassword, user.getPassword())) {
            throw new IllegalArgumentException("Invalid credentials");
        }
        return user;
    }

    @Transactional(readOnly = true)
    public User getByEmailOrThrow(String email) {
        String norm = email == null ? null : email.trim().toLowerCase();
        return userRepo.findByEmail(norm)
                .orElseThrow(() -> new IllegalStateException("User not found by email: " + email));
    }

    public List<User> getUsersByRole(Role role) {
        List<User> users = userRepo.findByRole(role);
        if (users.isEmpty()) {
            throw new IllegalStateException("No users found with role: " + role);
        }
        return users;
    }

    public User getUserById(Long id) {
        return userRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("User not found: " + id));
    }
    @Transactional(readOnly = true)
    public long countAllUsers() { return userRepo.count(); }

    @Transactional(readOnly = true)
    public long countByRole(Role role) { return userRepo.countByRole(role); }

    @Transactional(readOnly = true)
    public List<User> findAllAgents() { return userRepo.findAllByRole(Role.AGENT); }
}