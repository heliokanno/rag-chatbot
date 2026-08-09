package com.example.ragchatbot.application.dto;

import java.time.Instant;

public record MessageDto(Long id, String role, String content, Instant createdAt) {
}
