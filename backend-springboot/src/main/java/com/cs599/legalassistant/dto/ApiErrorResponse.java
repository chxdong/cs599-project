package com.cs599.legalassistant.dto;

import java.time.LocalDateTime;

public record ApiErrorResponse(
    String message,
    String path,
    LocalDateTime timestamp
) {
}
