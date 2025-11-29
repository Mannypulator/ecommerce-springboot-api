package com.ecommerce.userservice.application.service.impl;

import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ecommerce.common.event.UserCreatedEvent;
import com.ecommerce.config.RabbitMqConfig;
import com.ecommerce.userservice.adapter.dto.LoginResponse;
import com.ecommerce.userservice.application.service.UserService;
import com.ecommerce.userservice.domain.entity.User;
import com.ecommerce.userservice.domain.repository.UserRepository;
import com.ecommerce.userservice.infrastructure.util.JwtUtil;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RabbitTemplate rabbitTemplate;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Override
    @Transactional
    public CompletableFuture<User> createUser(String email, String firstName, String lastName, String password) {
        log.info("Creating user with email: {}", email);
        return CompletableFuture.supplyAsync(() -> {
            if (userRepository.existsByEmail(email)) {
                throw new RuntimeException("User with email " + email + " already exists");
            }

            String hashedPassword = passwordEncoder.encode(password);

            User user = User.builder()
                    .email(email)
                    .firstName(firstName)
                    .lastName(lastName)
                    .password(hashedPassword)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();

            User savedUser = userRepository.save(user);

            UserCreatedEvent event = new UserCreatedEvent(
                    savedUser.getId(),
                    savedUser.getEmail(),
                    savedUser.getFirstName(),
                    savedUser.getLastName(),
                    savedUser.getCreatedAt());

            rabbitTemplate.convertAndSend(RabbitMqConfig.USER_EXCHANGE, RabbitMqConfig.USER_CREATED_ROUTING_KEY, event);
            log.info("Published UserCreatedEvent for user ID: {}", savedUser.getId());
            return savedUser;
        });
    }

    @Override
    public CompletableFuture<User> getUserById(Long id) {
        log.info("Fetching user by ID: {}", id);
        return CompletableFuture.supplyAsync(() -> {
            return userRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("User not found with ID: " + id));

        });
    }

    @Override
    public CompletableFuture<User> getUserByEmail(String email) {
        log.info("Fetching user by email: {}", email);
        return CompletableFuture.supplyAsync(() -> {
            return userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found with email: " + email));
        });
    }

    @Override
    public CompletableFuture<LoginResponse> authenticateUser(String email, String password) {
        log.info("Authenticating user with email: {}", email);
        return CompletableFuture.supplyAsync(() -> {
            User user = userRepository.findByEmail(email.trim())
                    .orElseThrow(() -> new RuntimeException("Invalid email or password"));

            // Verify the provided password against the hashed password stored in the DB
            if (!passwordEncoder.matches(password, user.getPassword())) {
                throw new RuntimeException("Invalid email or password");
            }

            // If credentials are valid, generate a JWT token
            String token = jwtUtil.generateToken(user.getId(), user.getEmail());
            log.info("Authentication successful for user ID: {}", user.getId());

            return new LoginResponse(token, "Bearer"); // Return the token
        });
    }

}
