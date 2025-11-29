package com.ecommerce.common.event;

import java.time.LocalDateTime;

public record UserCreatedEvent(
    Long userId,
    String email,
    String firstName,
    String lastName,
    LocalDateTime createdAt

) {

}
