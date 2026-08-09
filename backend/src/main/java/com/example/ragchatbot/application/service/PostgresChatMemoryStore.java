package com.example.ragchatbot.application.service;

import com.example.ragchatbot.domain.entity.Conversation;
import com.example.ragchatbot.domain.entity.Message;
import com.example.ragchatbot.domain.entity.MessageRole;
import com.example.ragchatbot.infrastructure.persistence.ConversationRepository;
import com.example.ragchatbot.infrastructure.persistence.MessageRepository;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class PostgresChatMemoryStore implements ChatMemoryStore {

    private static final Logger log = LoggerFactory.getLogger(PostgresChatMemoryStore.class);

    private final MessageRepository messageRepository;
    private final ConversationRepository conversationRepository;

    public PostgresChatMemoryStore(MessageRepository messageRepository,
                                   ConversationRepository conversationRepository) {
        this.messageRepository = messageRepository;
        this.conversationRepository = conversationRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatMessage> getMessages(Object memoryId) {
        UUID conversationId = toUUID(memoryId);
        List<Message> messages = messageRepository.findTop20ByConversationIdOrderByCreatedAtAsc(conversationId);

        List<ChatMessage> chatMessages = new ArrayList<>(messages.size());
        for (Message message : messages) {
            chatMessages.add(toChatMessage(message));
        }
        return chatMessages;
    }

    @Override
    @Transactional
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        UUID conversationId = toUUID(memoryId);
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElse(null);

        if (conversation == null) {
            log.warn("Conversation not found for memoryId: {}", conversationId);
            return;
        }

        List<Message> existingMessages = messageRepository.findTop20ByConversationIdOrderByCreatedAtAsc(conversationId);
        int existingCount = existingMessages.size();

        if (messages.size() > existingCount) {
            List<ChatMessage> newMessages = messages.subList(existingCount, messages.size());
            for (ChatMessage chatMessage : newMessages) {
                Message entity = toMessageEntity(chatMessage, conversation);
                if (entity != null) {
                    messageRepository.save(entity);
                }
            }

            conversation.setLastMessageAt(Instant.now());
            conversationRepository.save(conversation);
        }
    }

    @Override
    @Transactional
    public void deleteMessages(Object memoryId) {
        UUID conversationId = toUUID(memoryId);
        List<Message> messages = messageRepository.findTop20ByConversationIdOrderByCreatedAtAsc(conversationId);
        if (!messages.isEmpty()) {
            messageRepository.deleteAll(messages);
        }
    }

    private UUID toUUID(Object memoryId) {
        if (memoryId instanceof UUID uuid) {
            return uuid;
        }
        return UUID.fromString(memoryId.toString());
    }

    private ChatMessage toChatMessage(Message message) {
        return switch (message.getRole()) {
            case USER -> UserMessage.from(message.getContent());
            case AI -> AiMessage.from(message.getContent());
        };
    }

    private Message toMessageEntity(ChatMessage chatMessage, Conversation conversation) {
        MessageRole role;
        String content;

        if (chatMessage instanceof UserMessage userMessage) {
            role = MessageRole.USER;
            content = userMessage.singleText();
        } else if (chatMessage instanceof AiMessage aiMessage) {
            role = MessageRole.AI;
            content = aiMessage.text();
        } else if (chatMessage instanceof SystemMessage) {
            return null;
        } else {
            throw new IllegalArgumentException("Unsupported ChatMessage type: " + chatMessage.getClass().getName());
        }

        return new Message(conversation, role, content);
    }
}
