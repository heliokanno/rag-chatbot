package com.example.ragchatbot.application.service;

import com.example.ragchatbot.application.dto.ChatResponse;
import com.example.ragchatbot.domain.entity.Conversation;
import com.example.ragchatbot.domain.entity.User;
import com.example.ragchatbot.domain.exception.ResourceNotFoundException;
import com.example.ragchatbot.domain.exception.ServiceUnavailableException;
import com.example.ragchatbot.infrastructure.config.UserScopedContentRetrieverFactory;
import com.example.ragchatbot.infrastructure.persistence.ConversationRepository;
import com.example.ragchatbot.infrastructure.persistence.UserRepository;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.rag.DefaultRetrievalAugmentor;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.service.AiServices;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ChatbotService {

    private static final Logger log = LoggerFactory.getLogger(ChatbotService.class);

    private final ChatLanguageModel chatLanguageModel;
    private final UserScopedContentRetrieverFactory contentRetrieverFactory;
    private final PostgresChatMemoryStore chatMemoryStore;
    private final ConversationRepository conversationRepository;
    private final UserRepository userRepository;

    public ChatbotService(ChatLanguageModel chatLanguageModel,
                          UserScopedContentRetrieverFactory contentRetrieverFactory,
                          PostgresChatMemoryStore chatMemoryStore,
                          ConversationRepository conversationRepository,
                          UserRepository userRepository) {
        this.chatLanguageModel = chatLanguageModel;
        this.contentRetrieverFactory = contentRetrieverFactory;
        this.chatMemoryStore = chatMemoryStore;
        this.conversationRepository = conversationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ChatResponse chat(Long userId, UUID conversationId, String message) {
        Conversation conversation = resolveConversation(userId, conversationId);

        try {
            ContentRetriever contentRetriever = contentRetrieverFactory.createForUser(userId);

            Assistant assistant = AiServices.builder(Assistant.class)
                    .chatLanguageModel(chatLanguageModel)
                    .chatMemoryProvider(memoryId -> MessageWindowChatMemory.builder()
                            .id(memoryId)
                            .maxMessages(20)
                            .chatMemoryStore(chatMemoryStore)
                            .build())
                    .retrievalAugmentor(DefaultRetrievalAugmentor.builder()
                            .contentRetriever(contentRetriever)
                            .build())
                    .build();

            String response = assistant.answer(conversation.getId(), message);
            return new ChatResponse(response, conversation.getId());
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (AccessDeniedException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error processing chat message for conversation {}: {}", conversation.getId(), e.getMessage(), e);
            throw new ServiceUnavailableException("Service temporarily unavailable");
        }
    }

    private Conversation resolveConversation(Long userId, UUID conversationId) {
        if (conversationId == null) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
            Conversation conversation = new Conversation(user);
            return conversationRepository.save(conversation);
        }

        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));

        if (!conversation.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Access denied");
        }

        return conversation;
    }

    /**
     * Interface que define o contrato do assistente AI.
     * O LangChain4j gera a implementação automaticamente via proxy.
     */
    interface Assistant {

        @dev.langchain4j.service.SystemMessage("""
                You are an intelligent assistant that answers questions based on the provided documents.
                If you cannot find the answer in the documents, say you do not have that information.
                Answer clearly and objectively.
                """)
        String answer(@dev.langchain4j.service.MemoryId UUID conversationId,
                      @dev.langchain4j.service.UserMessage String question);
    }
}
