package com.example.ragchatbot.application.dto;

import java.util.UUID;

public record UploadResponse(UUID documentId, int segmentCount) {
}
