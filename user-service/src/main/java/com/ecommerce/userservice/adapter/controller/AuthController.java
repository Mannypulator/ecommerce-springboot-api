package com.ecommerce.userservice.adapter.controller;

import com.ecommerce.userservice.adapter.dto.LoginRequest;
import com.ecommerce.userservice.adapter.dto.LoginResponse;
import com.ecommerce.userservice.application.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/auth") // Separate path for auth endpoints
@Slf4j
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @PostMapping("/login")
    public CompletableFuture<ResponseEntity<LoginResponse>> login(@Valid @RequestBody LoginRequest request) {
        log.info("Received login request for email: {}", request.email());
        return userService.authenticateUser(request.email(), request.password())
                .thenApply(loginResponse -> ResponseEntity.ok(loginResponse))
                .exceptionally(throwable -> {
                    log.error("Login failed: ", throwable);
                    // Check if the exception is due to invalid credentials
                    if (throwable.getCause() instanceof RuntimeException
                            && throwable.getCause().getMessage().contains("Invalid email or password")) {
                        return ResponseEntity.status(401).build(); // Unauthorized
                    }
                    // Handle other potential errors
                    return ResponseEntity.status(500).build(); // Internal Server Error
                });
    }

    // Optional: Add a logout endpoint if needed (typically client-side action, but
    // server can maintain blacklists)
    // @PostMapping("/logout")
    // public ResponseEntity<?> logout(HttpServletRequest request) { ... }
}