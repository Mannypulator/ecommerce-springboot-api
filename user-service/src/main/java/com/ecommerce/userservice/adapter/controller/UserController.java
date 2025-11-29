package com.ecommerce.userservice.adapter.controller;

import java.util.concurrent.CompletableFuture;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.userservice.adapter.dto.CreateUserRequest;
import com.ecommerce.userservice.adapter.dto.LoginRequest;
import com.ecommerce.userservice.adapter.dto.LoginResponse;
import com.ecommerce.userservice.adapter.dto.UserResponse;
import com.ecommerce.userservice.application.service.UserService;
import com.rabbitmq.client.RpcClient.Response;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("/api/users")
@Slf4j
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;

    @PostMapping
    public CompletableFuture<ResponseEntity<UserResponse>> createUser(@Valid @RequestBody CreateUserRequest request) {
        log.info("Received request to create user: {}", request.email());
        return userService.createUser(request.email(), request.firstName(), request.lastName(), request.password())
                .thenApply(user -> ResponseEntity.status(HttpStatus.CREATED)
                        .body(
                                new UserResponse(
                                        user.getId(),
                                        user.getEmail(),
                                        user.getFirstName(),
                                        user.getLastName(),
                                        user.getCreatedAt(),
                                        user.getUpdatedAt())))
                .exceptionally(throwable -> {
                    log.error("Error fetching user by ID: ", throwable);
                    // You might want to handle specific exceptions differently
                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
                });
    }

    @GetMapping("/{id}")
    public CompletableFuture<ResponseEntity<UserResponse>> getUserById(@PathVariable Long id) {
        log.info("Received request to get user by ID: {}", id);

        return userService.getUserById(id)
                .thenApply(user -> ResponseEntity.ok(
                        new UserResponse(
                                user.getId(),
                                user.getEmail(),
                                user.getFirstName(),
                                user.getLastName(),
                                user.getCreatedAt(),
                                user.getUpdatedAt())))
                .exceptionally(throwable -> {
                    log.error("Error fetching user by ID: ", throwable);
                    if (throwable.getCause() instanceof RuntimeException
                            && throwable.getCause().getMessage().contains("not found")) {
                        return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
                    }
                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
                });
    }

    @GetMapping("/email/{email}")
    public CompletableFuture<ResponseEntity<UserResponse>> getUserByEmail(@PathVariable String email) {
        log.info("Received request to get user by email: {}", email);
        return userService.getUserByEmail(email)
                .thenApply(user -> ResponseEntity.ok(
                        new UserResponse(
                                user.getId(),
                                user.getEmail(),
                                user.getFirstName(),
                                user.getLastName(),
                                user.getCreatedAt(),
                                user.getUpdatedAt())))
                .exceptionally(throwable -> {
                    log.error("Error fetching user by email: ", throwable);
                    if (throwable.getCause() instanceof RuntimeException
                            && throwable.getCause().getMessage().contains("not found")) {
                        return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
                    }
                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
                });
    }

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

}
