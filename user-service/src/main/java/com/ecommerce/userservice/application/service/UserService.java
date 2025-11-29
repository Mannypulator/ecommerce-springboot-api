package com.ecommerce.userservice.application.service;

import java.util.concurrent.CompletableFuture;

import com.ecommerce.userservice.adapter.dto.LoginResponse;
import com.ecommerce.userservice.domain.entity.User;

public interface UserService {
    CompletableFuture<User> createUser(String email, String firstName, String lastName, String password);
    CompletableFuture<User> getUserById(Long id);
    CompletableFuture<User> getUserByEmail(String email);
    CompletableFuture<LoginResponse> authenticateUser(String email, String password);
}
