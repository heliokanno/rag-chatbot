package com.example.ragchatbot.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "rag")
public record RagProperties(
    int chunkSize,
    int chunkOverlap,
    int topK,
    double similarityThreshold,
    String documentsPath
) {}
