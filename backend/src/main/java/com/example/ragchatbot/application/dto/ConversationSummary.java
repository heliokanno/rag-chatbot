package com.example.ragchatbot.application.dto;

import java.time.Instant;
import java.util.UUID;

public record ConversationSummary(UUID id, String preview, Instant lastMessageAt) {
}
