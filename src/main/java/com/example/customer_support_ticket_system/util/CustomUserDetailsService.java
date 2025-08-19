package com.example.customer_support_ticket_system.util;

import com.example.customer_support_ticket_system.model.User;
import com.example.customer_support_ticket_system.repository.UserRepo;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepo userRepo;

    public CustomUserDetailsService(UserRepo userRepo) {
        this.userRepo = userRepo;
    }

    /**
     * Spring Security burada "username" parametresi ile gelir.
     * Bizim sistemde username yerine email kullanıyoruz.
     */
    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        String normalized = email.toLowerCase().trim();

        User user = userRepo.findByEmail(normalized)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + email));

        return org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())   // burada email kullanılıyor
                .password(user.getPassword())    // hashed password (BCrypt)
                .roles(user.getRole().name())    // enum’dan role string
                .build();
    }
}