package com.example.ragchatbot.application.dto;

import java.util.UUID;

public record KnowledgeIngestResponse(UUID documentId, int segmentCount, String domain, String category, String sourceType) {
}
