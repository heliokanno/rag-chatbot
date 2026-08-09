package com.example.ragchatbot.application.dto;

import java.util.UUID;

public record ChatResponse(String response, UUID conversationId) {
}
