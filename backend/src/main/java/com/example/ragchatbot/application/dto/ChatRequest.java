package com.example.ragchatbot.application.dto;

import java.util.UUID;

public record ChatRequest(String message, UUID conversationId) {
}
