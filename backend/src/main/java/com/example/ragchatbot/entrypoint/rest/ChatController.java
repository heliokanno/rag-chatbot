package com.example.ragchatbot.entrypoint.rest;

import com.example.ragchatbot.application.dto.ChatRequest;
import com.example.ragchatbot.application.dto.ChatResponse;
import com.example.ragchatbot.application.service.ChatbotService;
import com.example.ragchatbot.domain.entity.User;
import com.example.ragchatbot.domain.exception.ValidationException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatbotService chatbotService;

    public ChatController(ChatbotService chatbotService) {
        this.chatbotService = chatbotService;
    }

    @PostMapping
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request,
                                             @AuthenticationPrincipal User user) {
        if (request.message() == null || request.message().isBlank()) {
            throw new ValidationException("Message is required");
        }

        ChatResponse response = chatbotService.chat(user.getId(), request.conversationId(), request.message());
        return ResponseEntity.ok(response);
    }
}
