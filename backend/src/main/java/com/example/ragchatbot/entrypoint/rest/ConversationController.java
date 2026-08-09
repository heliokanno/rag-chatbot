package com.example.ragchatbot.entrypoint.rest;

import com.example.ragchatbot.application.dto.ConversationSummary;
import com.example.ragchatbot.application.dto.MessageDto;
import com.example.ragchatbot.application.service.ConversationService;
import com.example.ragchatbot.domain.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @GetMapping
    public ResponseEntity<Page<ConversationSummary>> listConversations(
            @AuthenticationPrincipal User user,
            Pageable pageable) {
        Page<ConversationSummary> conversations = conversationService.listConversations(user.getId(), pageable);
        return ResponseEntity.ok(conversations);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Page<MessageDto>> getConversation(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id,
            Pageable pageable) {
        Page<MessageDto> messages = conversationService.getConversation(user.getId(), id, pageable);
        return ResponseEntity.ok(messages);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteConversation(
            @AuthenticationPrincipal User user,
            @PathVariable UUID id) {
        conversationService.deleteConversation(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
