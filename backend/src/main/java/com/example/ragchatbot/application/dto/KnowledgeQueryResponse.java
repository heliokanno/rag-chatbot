package com.example.ragchatbot.application.dto;

import java.util.List;

public record KnowledgeQueryResponse(String answer, String confidenceLevel, List<SourceInfo> sources) {
}
