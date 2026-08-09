package com.example.ragchatbot.entrypoint.rest;

import com.example.ragchatbot.application.dto.KnowledgeQueryRequest;
import com.example.ragchatbot.application.dto.KnowledgeQueryResponse;
import com.example.ragchatbot.application.service.KnowledgeQueryService;
import com.example.ragchatbot.domain.entity.User;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rag")
public class RagQueryController {

    private final KnowledgeQueryService knowledgeQueryService;

    public RagQueryController(KnowledgeQueryService knowledgeQueryService) {
        this.knowledgeQueryService = knowledgeQueryService;
    }

    @PostMapping("/query")
    public ResponseEntity<KnowledgeQueryResponse> query(
            @RequestBody KnowledgeQueryRequest request,
            @AuthenticationPrincipal User user) {
        KnowledgeQueryResponse response = knowledgeQueryService.query(user.getId(), request);
        return ResponseEntity.ok(response);
    }
}
