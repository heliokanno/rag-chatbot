package com.example.ragchatbot.application.dto;

import java.util.List;

public record KnowledgeQueryRequest(
        String question,
        List<String> domains,
        List<String> categories,
        Integer topK
) {
}
