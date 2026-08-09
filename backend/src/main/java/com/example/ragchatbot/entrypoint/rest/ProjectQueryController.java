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

import java.util.List;

@RestController
@RequestMapping("/api/project")
public class ProjectQueryController {

    private final KnowledgeQueryService knowledgeQueryService;

    public ProjectQueryController(KnowledgeQueryService knowledgeQueryService) {
        this.knowledgeQueryService = knowledgeQueryService;
    }

    @PostMapping("/query")
    public ResponseEntity<KnowledgeQueryResponse> query(
            @RequestBody KnowledgeQueryRequest request,
            @AuthenticationPrincipal User user) {

        KnowledgeQueryRequest projectRequest = new KnowledgeQueryRequest(
                request.question(),
                List.of("PROJECT", "DEVELOPMENT"),
                request.categories(),
                request.topK()
        );

        KnowledgeQueryResponse response = knowledgeQueryService.query(user.getId(), projectRequest);
        return ResponseEntity.ok(response);
    }
}
