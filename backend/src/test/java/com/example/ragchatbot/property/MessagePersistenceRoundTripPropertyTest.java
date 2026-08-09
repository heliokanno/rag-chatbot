package com.example.ragchatbot.property;

import com.example.ragchatbot.domain.entity.Conversation;
import com.example.ragchatbot.domain.entity.Message;
import com.example.ragchatbot.domain.entity.MessageRole;
import com.example.ragchatbot.domain.entity.User;
import com.example.ragchatbot.infrastructure.persistence.ConversationRepository;
import com.example.ragchatbot.infrastructure.persistence.MessageRepository;
import com.example.ragchatbot.application.service.PostgresChatMemoryStore;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import net.jqwik.api.*;
import net.jqwik.api.lifecycle.BeforeProperty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Property 2: Message persistence round-trip
 *
 * For any user message and its corresponding AI response, after the
 * ChatMemoryStore persists them, retrieving the conversation history
 * SHALL return both messages with identical content and correct ordering
 * (user message before AI response).
 *
 * <p><b>Validates: Requirements 1.3, 1.4</b></p>
 */
@Tag("full-platform-upgrade")
class MessagePersistenceRoundTripPropertyTest {

    private MessageRepository messageRepository;
    private ConversationRepository conversationRepository;
    private PostgresChatMemoryStore chatMemoryStore;
    private List<Message> savedMessages;
    private Conversation testConversation;
    private UUID conversationId;

    @BeforeProperty
    void setUp() {
        messageRepository = mock(MessageRepository.class);
        conversationRepository = mock(ConversationRepository.class);
        chatMemoryStore = new PostgresChatMemoryStore(messageRepository, conversationRepository);

        savedMessages = new ArrayList<>();
        conversationId = UUID.randomUUID();

        // Set up test conversation
        User user = new User();
        user.setId(1L);
        testConversation = new Conversation(user);
        testConversation.setId(conversationId);

        // Mock conversationRepository to return the test conversation
        when(conversationRepository.findById(conversationId))
                .thenReturn(Optional.of(testConversation));
        when(conversationRepository.save(any(Conversation.class)))
                .thenReturn(testConversation);

        // Mock messageRepository to track saved messages
        when(messageRepository.save(any(Message.class)))
                .thenAnswer(invocation -> {
                    Message msg = invocation.getArgument(0);
                    savedMessages.add(msg);
                    return msg;
                });

        // Initially no messages exist
        when(messageRepository.findTop20ByConversationIdOrderByCreatedAtAsc(conversationId))
                .thenReturn(Collections.emptyList());
    }

    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void persistedMessagePairsHaveCorrectContentAndOrdering(
            @ForAll("nonEmptyStrings") String userContent,
            @ForAll("nonEmptyStrings") String aiContent) {

        // Reset saved messages for each trial
        savedMessages.clear();
        when(messageRepository.findTop20ByConversationIdOrderByCreatedAtAsc(conversationId))
                .thenReturn(Collections.emptyList());

        // Create a user message + AI response pair
        List<ChatMessage> messages = List.of(
                UserMessage.from(userContent),
                AiMessage.from(aiContent)
        );

        // Persist via updateMessages
        chatMemoryStore.updateMessages(conversationId, messages);

        // Verify exactly 2 messages were saved
        assertThat(savedMessages).hasSize(2);

        // Verify the first saved message is the USER message with correct content
        Message firstSaved = savedMessages.get(0);
        assertThat(firstSaved.getRole()).isEqualTo(MessageRole.USER);
        assertThat(firstSaved.getContent()).isEqualTo(userContent);
        assertThat(firstSaved.getConversation()).isEqualTo(testConversation);

        // Verify the second saved message is the AI message with correct content
        Message secondSaved = savedMessages.get(1);
        assertThat(secondSaved.getRole()).isEqualTo(MessageRole.AI);
        assertThat(secondSaved.getContent()).isEqualTo(aiContent);
        assertThat(secondSaved.getConversation()).isEqualTo(testConversation);
    }

    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void retrievedMessagesMatchPersistedContentAndOrdering(
            @ForAll("nonEmptyStrings") String userContent,
            @ForAll("nonEmptyStrings") String aiContent) {

        // Simulate that messages have been persisted in the database
        Message userMsg = new Message(testConversation, MessageRole.USER, userContent);
        Message aiMsg = new Message(testConversation, MessageRole.AI, aiContent);

        when(messageRepository.findTop20ByConversationIdOrderByCreatedAtAsc(conversationId))
                .thenReturn(List.of(userMsg, aiMsg));

        // Retrieve via getMessages
        List<ChatMessage> retrieved = chatMemoryStore.getMessages(conversationId);

        // Verify exactly 2 messages retrieved
        assertThat(retrieved).hasSize(2);

        // Verify ordering: user message first, AI message second
        assertThat(retrieved.get(0)).isInstanceOf(UserMessage.class);
        assertThat(((UserMessage) retrieved.get(0)).singleText()).isEqualTo(userContent);

        assertThat(retrieved.get(1)).isInstanceOf(AiMessage.class);
        assertThat(((AiMessage) retrieved.get(1)).text()).isEqualTo(aiContent);
    }

    // --- Generators ---

    @Provide
    Arbitrary<String> nonEmptyStrings() {
        return Arbitraries.strings()
                .alpha()
                .ofMinLength(1)
                .ofMaxLength(200)
                .map(s -> s.length() > 0 ? s : "a");
    }
}
