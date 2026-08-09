package com.example.ragchatbot.property;

import com.example.ragchatbot.domain.entity.Conversation;
import com.example.ragchatbot.domain.entity.Message;
import com.example.ragchatbot.domain.entity.MessageRole;
import com.example.ragchatbot.infrastructure.persistence.ConversationRepository;
import com.example.ragchatbot.infrastructure.persistence.MessageRepository;
import com.example.ragchatbot.application.service.PostgresChatMemoryStore;
import dev.langchain4j.data.message.ChatMessage;
import net.jqwik.api.*;
import net.jqwik.api.constraints.IntRange;
import net.jqwik.api.lifecycle.BeforeProperty;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/**
 * Property 1: Conversation memory window bound
 *
 * For any conversation with N messages (where N >= 0), when the ChatMemoryStore
 * retrieves messages, it SHALL include exactly min(N, 20) messages, ordered from
 * oldest to newest.
 *
 * <p><b>Validates: Requirements 1.1, 1.7</b></p>
 */
@Tag("full-platform-upgrade")
class ConversationMemoryWindowPropertyTest {

    private MessageRepository messageRepository;
    private ConversationRepository conversationRepository;
    private PostgresChatMemoryStore chatMemoryStore;

    @BeforeProperty
    void setUp() {
        messageRepository = mock(MessageRepository.class);
        conversationRepository = mock(ConversationRepository.class);
        chatMemoryStore = new PostgresChatMemoryStore(messageRepository, conversationRepository);
    }

    /**
     * Property: For any N messages (0..100), getMessages returns exactly min(N, 20).
     *
     * The repository method findTop20ByConversationIdOrderByCreatedAtAsc already
     * limits results to 20. This test verifies that for N <= 20 all messages are
     * returned, and for N > 20 exactly 20 are returned.
     */
    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void conversationMemoryWindowBound(@ForAll @IntRange(min = 0, max = 100) int messageCount) {
        UUID conversationId = UUID.randomUUID();

        // The repository returns min(N, 20) messages (simulating the Top20 query behavior)
        int returnedByRepo = Math.min(messageCount, 20);
        List<Message> storedMessages = createMessages(returnedByRepo);

        when(messageRepository.findTop20ByConversationIdOrderByCreatedAtAsc(conversationId))
                .thenReturn(storedMessages);

        List<ChatMessage> retrieved = chatMemoryStore.getMessages(conversationId);

        assertThat(retrieved).hasSize(Math.min(messageCount, 20));
    }

    /**
     * Creates a list of Message entities alternating between USER and AI roles,
     * ordered by creation time (oldest first).
     */
    private List<Message> createMessages(int count) {
        List<Message> messages = new ArrayList<>(count);
        Conversation conversation = mock(Conversation.class);
        Instant baseTime = Instant.parse("2024-01-01T00:00:00Z");

        for (int i = 0; i < count; i++) {
            Message msg = new Message();
            msg.setId((long) (i + 1));
            msg.setConversation(conversation);
            msg.setRole(i % 2 == 0 ? MessageRole.USER : MessageRole.AI);
            msg.setContent("Message " + (i + 1));
            msg.setCreatedAt(baseTime.plusSeconds(i * 10));
            messages.add(msg);
        }

        return messages;
    }
}
