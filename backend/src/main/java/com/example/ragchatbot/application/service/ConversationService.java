package com.example.ragchatbot.application.service;

import com.example.ragchatbot.application.dto.ConversationSummary;
import com.example.ragchatbot.application.dto.MessageDto;
import com.example.ragchatbot.domain.entity.Conversation;
import com.example.ragchatbot.domain.entity.Message;
import com.example.ragchatbot.domain.exception.ResourceNotFoundException;
import com.example.ragchatbot.infrastructure.persistence.ConversationRepository;
import com.example.ragchatbot.infrastructure.persistence.MessageRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;

    public ConversationService(ConversationRepository conversationRepository,
                               MessageRepository messageRepository) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
    }

    public Page<ConversationSummary> listConversations(Long userId, Pageable pageable) {
        Pageable capped = capPageSize(pageable, 100);
        Page<Conversation> conversations = conversationRepository.findByUserIdOrderByLastMessageAtDesc(userId, capped);
        return conversations.map(this::toConversationSummary);
    }

    public Page<MessageDto> getConversation(Long userId, UUID conversationId, Pageable pageable) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));
        if (!conversation.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Access denied");
        }
        Pageable capped = capPageSize(pageable, 200);
        Page<Message> messages = messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId, capped);
        return messages.map(this::toMessageDto);
    }

    @Transactional
    public void deleteConversation(Long userId, UUID conversationId) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));
        if (!conversation.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Access denied");
        }
        conversationRepository.delete(conversation);
    }

    private Pageable capPageSize(Pageable pageable, int maxSize) {
        if (pageable.getPageSize() > maxSize) {
            return PageRequest.of(pageable.getPageNumber(), maxSize, pageable.getSort());
        }
        return pageable;
    }

    private ConversationSummary toConversationSummary(Conversation conversation) {
        String preview = messageRepository.findFirstByConversationIdOrderByCreatedAtAsc(conversation.getId())
                .map(message -> truncate(message.getContent(), 100))
                .orElse(conversation.getCreatedAt().toString());
        return new ConversationSummary(conversation.getId(), preview, conversation.getLastMessageAt());
    }

    private MessageDto toMessageDto(Message message) {
        return new MessageDto(
                message.getId(),
                message.getRole().name(),
                message.getContent(),
                message.getCreatedAt()
        );
    }

    private String truncate(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength);
    }
}
