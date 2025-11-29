package com.ecommerce.userservice.adapter.dto;

public record LoginResponse(
        String token,
        String tokenType
) {
}
