package com.example.customer_support_ticket_system.controller;

import com.example.customer_support_ticket_system.config.CookieProperties;
import com.example.customer_support_ticket_system.config.JwtUtil;
import com.example.customer_support_ticket_system.dto.*;
import com.example.customer_support_ticket_system.model.Role;
import com.example.customer_support_ticket_system.model.User;
import com.example.customer_support_ticket_system.service.RefreshTokenService;
import com.example.customer_support_ticket_system.service.UserService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.List;


@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final RefreshTokenService refreshTokenService;
    private final CookieProperties cookieProperties;

    public UserController(UserService userService, JwtUtil jwtUtil,  RefreshTokenService refreshTokenService, CookieProperties cookieProperties) {
        this.userService = userService;
        this.jwtUtil = jwtUtil;
        this.refreshTokenService = refreshTokenService;
        this.cookieProperties = cookieProperties;
    }

    @PostMapping("/create")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody UserCreateRequest req) {
        User u = new User();
        u.setEmail(req.email());
        u.setPassword(req.password());
        User saved = userService.addUser(u);
        return new UserResponse(saved.getId(), saved.getEmail(), saved.getRole());
    }


    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest req, HttpServletResponse response) {
        User user = userService.authenticate(req.email(), req.password());

        String accessToken = jwtUtil.generateAccessToken(user.getEmail());
        String refreshToken = jwtUtil.generateRefreshToken(user.getEmail());

        refreshTokenService.deleteByUser(user.getId());
        Instant expiry = Instant.now().plusMillis(jwtUtil.getRefreshTokenExpirationMs());
        refreshTokenService.saveRefreshToken(user, refreshToken, expiry);

        // Cookie settings
        ResponseCookie accessCookie = ResponseCookie.from("accessToken", accessToken)
                .httpOnly(true)
                .secure(cookieProperties.isSecure())
                .path("/")
                .maxAge(300) // 5 dk
                .sameSite("Strict")
                .build();

        ResponseCookie refreshCookie = ResponseCookie.from("refreshToken", refreshToken)
                .httpOnly(true)
                .secure(cookieProperties.isSecure())
                .path("/")
                .maxAge(7 * 24 * 60 * 60) // 7 gün
                .sameSite("Strict")
                .build();

        response.addHeader("Set-Cookie", accessCookie.toString());
        response.addHeader("Set-Cookie", refreshCookie.toString());


        return ResponseEntity.ok(new LoginResponse(accessToken, refreshToken));
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(
            @CookieValue(value = "refreshToken", required = false) String refreshToken,
            HttpServletResponse response) {

        if (refreshToken == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        var userOpt = refreshTokenService.findUserByRefreshTokenIfValid(refreshToken);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        var user = userOpt.get();


        String newAccessToken = jwtUtil.generateAccessToken(user.getEmail());


        ResponseCookie accessCookie = ResponseCookie.from("accessToken", newAccessToken)
                .httpOnly(true)
                .secure(cookieProperties.isSecure())
                .path("/")
                .maxAge(300)         // 5 dk
                .sameSite("Strict")
                .build();
        response.addHeader("Set-Cookie", accessCookie.toString());

        return ResponseEntity.ok(new LoginResponse(newAccessToken, refreshToken));
    }

    @GetMapping("/usersbyrole")
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserRoleResponse> getUsersByRole(@RequestParam Role role) {
        return userService.getUsersByRole(role).stream()
                .map(u -> new UserRoleResponse(u.getId(), u.getEmail(), u.getRole()))
                .toList();
    }


    @GetMapping("/{id}")
    public UserResponse getById(@PathVariable Long id) {
        User u = userService.getUserById(id);
        return new UserResponse(u.getId(), u.getEmail(), u.getRole());
    }
}