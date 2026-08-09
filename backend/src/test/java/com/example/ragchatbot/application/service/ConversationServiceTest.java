package com.example.ragchatbot.application.service;

import com.example.ragchatbot.application.dto.ConversationSummary;
import com.example.ragchatbot.application.dto.MessageDto;
import com.example.ragchatbot.domain.entity.Conversation;
import com.example.ragchatbot.domain.entity.Message;
import com.example.ragchatbot.domain.entity.MessageRole;
import com.example.ragchatbot.domain.entity.User;
import com.example.ragchatbot.domain.exception.ResourceNotFoundException;
import com.example.ragchatbot.infrastructure.persistence.ConversationRepository;
import com.example.ragchatbot.infrastructure.persistence.MessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConversationServiceTest {

    @Mock
    private ConversationRepository conversationRepository;

    @Mock
    private MessageRepository messageRepository;

    private ConversationService conversationService;

    private User user;
    private Conversation conversation;
    private UUID conversationId;

    @BeforeEach
    void setUp() {
        conversationService = new ConversationService(conversationRepository, messageRepository);

        user = new User("testuser", "hashedpass");
        user.setId(1L);

        conversationId = UUID.randomUUID();
        conversation = new Conversation(user);
        conversation.setId(conversationId);
        conversation.setLastMessageAt(Instant.now());
    }

    // --- listConversations tests ---

    @Test
    void listConversations_shouldReturnPagedResults() {
        Pageable pageable = PageRequest.of(0, 20);
        Message firstMessage = new Message(conversation, MessageRole.USER, "Hello there");
        firstMessage.setId(1L);

        Page<Conversation> conversationPage = new PageImpl<>(List.of(conversation), pageable, 1);
        when(conversationRepository.findByUserIdOrderByLastMessageAtDesc(eq(1L), any(Pageable.class)))
                .thenReturn(conversationPage);
        when(messageRepository.findFirstByConversationIdOrderByCreatedAtAsc(conversationId))
                .thenReturn(Optional.of(firstMessage));

        Page<ConversationSummary> result = conversationService.listConversations(1L, pageable);

        assertEquals(1, result.getTotalElements());
        ConversationSummary summary = result.getContent().get(0);
        assertEquals(conversationId, summary.id());
        assertEquals("Hello there", summary.preview());
    }

    @Test
    void listConversations_shouldCapPageSizeAt100() {
        Pageable oversized = PageRequest.of(0, 150);
        Page<Conversation> emptyPage = new PageImpl<>(List.of(), PageRequest.of(0, 100), 0);
        when(conversationRepository.findByUserIdOrderByLastMessageAtDesc(eq(1L), any(Pageable.class)))
                .thenReturn(emptyPage);

        conversationService.listConversations(1L, oversized);

        verify(conversationRepository).findByUserIdOrderByLastMessageAtDesc(eq(1L), argThat(p -> p.getPageSize() == 100));
    }

    @Test
    void listConversations_shouldUseFallbackPreviewWhenNoMessages() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<Conversation> conversationPage = new PageImpl<>(List.of(conversation), pageable, 1);
        when(conversationRepository.findByUserIdOrderByLastMessageAtDesc(eq(1L), any(Pageable.class)))
                .thenReturn(conversationPage);
        when(messageRepository.findFirstByConversationIdOrderByCreatedAtAsc(conversationId))
                .thenReturn(Optional.empty());

        Page<ConversationSummary> result = conversationService.listConversations(1L, pageable);

        ConversationSummary summary = result.getContent().get(0);
        assertEquals(conversation.getCreatedAt().toString(), summary.preview());
    }

    @Test
    void listConversations_shouldTruncatePreviewAt100Chars() {
        Pageable pageable = PageRequest.of(0, 20);
        String longContent = "a".repeat(200);
        Message longMessage = new Message(conversation, MessageRole.USER, longContent);
        longMessage.setId(1L);

        Page<Conversation> conversationPage = new PageImpl<>(List.of(conversation), pageable, 1);
        when(conversationRepository.findByUserIdOrderByLastMessageAtDesc(eq(1L), any(Pageable.class)))
                .thenReturn(conversationPage);
        when(messageRepository.findFirstByConversationIdOrderByCreatedAtAsc(conversationId))
                .thenReturn(Optional.of(longMessage));

        Page<ConversationSummary> result = conversationService.listConversations(1L, pageable);

        ConversationSummary summary = result.getContent().get(0);
        assertEquals(100, summary.preview().length());
    }

    // --- getConversation tests ---

    @Test
    void getConversation_shouldReturnMessages() {
        Pageable pageable = PageRequest.of(0, 50);
        Message msg = new Message(conversation, MessageRole.USER, "Test message");
        msg.setId(1L);
        msg.setCreatedAt(Instant.now());

        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(conversation));
        Page<Message> messagePage = new PageImpl<>(List.of(msg), pageable, 1);
        when(messageRepository.findByConversationIdOrderByCreatedAtAsc(eq(conversationId), any(Pageable.class)))
                .thenReturn(messagePage);

        Page<MessageDto> result = conversationService.getConversation(1L, conversationId, pageable);

        assertEquals(1, result.getTotalElements());
        MessageDto dto = result.getContent().get(0);
        assertEquals(1L, dto.id());
        assertEquals("USER", dto.role());
        assertEquals("Test message", dto.content());
    }

    @Test
    void getConversation_shouldCapPageSizeAt200() {
        Pageable oversized = PageRequest.of(0, 300);

        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(conversation));
        Page<Message> emptyPage = new PageImpl<>(List.of(), PageRequest.of(0, 200), 0);
        when(messageRepository.findByConversationIdOrderByCreatedAtAsc(eq(conversationId), any(Pageable.class)))
                .thenReturn(emptyPage);

        conversationService.getConversation(1L, conversationId, oversized);

        verify(messageRepository).findByConversationIdOrderByCreatedAtAsc(eq(conversationId), argThat(p -> p.getPageSize() == 200));
    }

    @Test
    void getConversation_shouldThrow404WhenNotFound() {
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> conversationService.getConversation(1L, conversationId, PageRequest.of(0, 50)));
        assertEquals("Conversation not found", ex.getMessage());
    }

    @Test
    void getConversation_shouldThrow403WhenOwnedByAnotherUser() {
        User otherUser = new User("other", "hash");
        otherUser.setId(2L);
        Conversation otherConversation = new Conversation(otherUser);
        otherConversation.setId(conversationId);

        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(otherConversation));

        AccessDeniedException ex = assertThrows(AccessDeniedException.class,
                () -> conversationService.getConversation(1L, conversationId, PageRequest.of(0, 50)));
        assertEquals("Access denied", ex.getMessage());
    }

    // --- deleteConversation tests ---

    @Test
    void deleteConversation_shouldDeleteWhenOwner() {
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(conversation));

        conversationService.deleteConversation(1L, conversationId);

        verify(conversationRepository).delete(conversation);
    }

    @Test
    void deleteConversation_shouldThrow404WhenNotFound() {
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> conversationService.deleteConversation(1L, conversationId));
        assertEquals("Conversation not found", ex.getMessage());
    }

    @Test
    void deleteConversation_shouldThrow403WhenOwnedByAnotherUser() {
        User otherUser = new User("other", "hash");
        otherUser.setId(2L);
        Conversation otherConversation = new Conversation(otherUser);
        otherConversation.setId(conversationId);

        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(otherConversation));

        AccessDeniedException ex = assertThrows(AccessDeniedException.class,
                () -> conversationService.deleteConversation(1L, conversationId));
        assertEquals("Access denied", ex.getMessage());
    }
}
