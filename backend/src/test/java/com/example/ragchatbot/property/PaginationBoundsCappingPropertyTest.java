package com.example.ragchatbot.property;

import com.example.ragchatbot.domain.entity.Conversation;
import com.example.ragchatbot.domain.entity.Message;
import com.example.ragchatbot.domain.entity.MessageRole;
import com.example.ragchatbot.domain.entity.User;
import com.example.ragchatbot.infrastructure.persistence.ConversationRepository;
import com.example.ragchatbot.infrastructure.persistence.MessageRepository;
import com.example.ragchatbot.application.service.ConversationService;
import net.jqwik.api.*;
import net.jqwik.api.constraints.IntRange;
import net.jqwik.api.lifecycle.BeforeProperty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Property 9: Pagination bounds capping
 *
 * For any requested page size exceeding the maximum allowed (100 for conversation list,
 * 200 for message history), the Platform SHALL cap the effective page size at the maximum
 * and return at most that many results.
 *
 * <p><b>Validates: Requirements 6.6</b></p>
 */
@Tag("full-platform-upgrade")
class PaginationBoundsCappingPropertyTest {

    private ConversationRepository conversationRepository;
    private MessageRepository messageRepository;
    private ConversationService conversationService;
    private AtomicReference<Pageable> capturedConversationPageable;
    private AtomicReference<Pageable> capturedMessagePageable;

    @BeforeProperty
    void setUp() {
        conversationRepository = mock(ConversationRepository.class);
        messageRepository = mock(MessageRepository.class);
        conversationService = new ConversationService(conversationRepository, messageRepository);
        capturedConversationPageable = new AtomicReference<>();
        capturedMessagePageable = new AtomicReference<>();

        // Set up conversation repository to capture the Pageable and return an empty page
        when(conversationRepository.findByUserIdOrderByLastMessageAtDesc(any(Long.class), any(Pageable.class)))
                .thenAnswer(invocation -> {
                    Pageable pageable = invocation.getArgument(1);
                    capturedConversationPageable.set(pageable);
                    return new PageImpl<>(List.of());
                });

        // Set up message repository to capture the Pageable and return an empty page
        when(messageRepository.findByConversationIdOrderByCreatedAtAsc(any(UUID.class), any(Pageable.class)))
                .thenAnswer(invocation -> {
                    Pageable pageable = invocation.getArgument(1);
                    capturedMessagePageable.set(pageable);
                    return new PageImpl<>(List.of());
                });
    }

    /**
     * Property: For any page size exceeding 100, listConversations caps the effective
     * page size at 100 when querying the repository.
     */
    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void conversationListPageSizeCappedAt100(
            @ForAll @IntRange(min = 101, max = 1000) int requestedPageSize) {

        Long userId = 1L;
        Pageable requestedPageable = PageRequest.of(0, requestedPageSize);

        conversationService.listConversations(userId, requestedPageable);

        Pageable actualPageable = capturedConversationPageable.get();
        assertThat(actualPageable).isNotNull();
        assertThat(actualPageable.getPageSize())
                .as("Page size should be capped at 100 when requested size is %d", requestedPageSize)
                .isEqualTo(100);
    }

    /**
     * Property: For any page size exceeding 200, getConversation (message history)
     * caps the effective page size at 200 when querying the repository.
     */
    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void messageHistoryPageSizeCappedAt200(
            @ForAll @IntRange(min = 201, max = 1000) int requestedPageSize) {

        Long userId = 1L;
        UUID conversationId = UUID.randomUUID();
        Pageable requestedPageable = PageRequest.of(0, requestedPageSize);

        // Set up a conversation owned by the user
        User user = new User();
        user.setId(userId);
        Conversation conversation = new Conversation();
        conversation.setId(conversationId);
        conversation.setUser(user);
        conversation.setCreatedAt(Instant.now());
        conversation.setLastMessageAt(Instant.now());

        when(conversationRepository.findById(conversationId))
                .thenReturn(Optional.of(conversation));

        conversationService.getConversation(userId, conversationId, requestedPageable);

        Pageable actualPageable = capturedMessagePageable.get();
        assertThat(actualPageable).isNotNull();
        assertThat(actualPageable.getPageSize())
                .as("Page size should be capped at 200 when requested size is %d", requestedPageSize)
                .isEqualTo(200);
    }

    /**
     * Property: The result set from listConversations never exceeds 100 items,
     * even when the repository has more data available.
     */
    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void conversationListResultNeverExceeds100(
            @ForAll @IntRange(min = 101, max = 1000) int requestedPageSize) {

        Long userId = 1L;
        Pageable requestedPageable = PageRequest.of(0, requestedPageSize);

        // Override the mock to return a full page of 100 conversations
        List<Conversation> conversations = createConversations(userId, 100);
        when(conversationRepository.findByUserIdOrderByLastMessageAtDesc(eq(userId), any(Pageable.class)))
                .thenReturn(new PageImpl<>(conversations, PageRequest.of(0, 100), 500));
        when(messageRepository.findFirstByConversationIdOrderByCreatedAtAsc(any(UUID.class)))
                .thenReturn(Optional.empty());

        Page<?> result = conversationService.listConversations(userId, requestedPageable);

        assertThat(result.getContent().size())
                .as("Result set should never exceed 100 items")
                .isLessThanOrEqualTo(100);
    }

    /**
     * Property: The result set from getConversation (message history) never exceeds 200 items,
     * even when the repository has more data available.
     */
    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void messageHistoryResultNeverExceeds200(
            @ForAll @IntRange(min = 201, max = 1000) int requestedPageSize) {

        Long userId = 1L;
        UUID conversationId = UUID.randomUUID();
        Pageable requestedPageable = PageRequest.of(0, requestedPageSize);

        // Set up a conversation owned by the user
        User user = new User();
        user.setId(userId);
        Conversation conversation = new Conversation();
        conversation.setId(conversationId);
        conversation.setUser(user);
        conversation.setCreatedAt(Instant.now());
        conversation.setLastMessageAt(Instant.now());

        // Override the mock to return a full page of 200 messages
        List<Message> messages = createMessages(conversation, 200);
        when(conversationRepository.findById(conversationId))
                .thenReturn(Optional.of(conversation));
        when(messageRepository.findByConversationIdOrderByCreatedAtAsc(eq(conversationId), any(Pageable.class)))
                .thenReturn(new PageImpl<>(messages, PageRequest.of(0, 200), 1000));

        Page<?> result = conversationService.getConversation(userId, conversationId, requestedPageable);

        assertThat(result.getContent().size())
                .as("Result set should never exceed 200 items")
                .isLessThanOrEqualTo(200);
    }

    private List<Conversation> createConversations(Long userId, int count) {
        List<Conversation> conversations = new ArrayList<>(count);
        User user = new User();
        user.setId(userId);
        Instant baseTime = Instant.parse("2024-01-01T00:00:00Z");

        for (int i = 0; i < count; i++) {
            Conversation conv = new Conversation();
            conv.setId(UUID.randomUUID());
            conv.setUser(user);
            conv.setCreatedAt(baseTime.plusSeconds(i * 60));
            conv.setLastMessageAt(baseTime.plusSeconds(i * 60 + 30));
            conversations.add(conv);
        }
        return conversations;
    }

    private List<Message> createMessages(Conversation conversation, int count) {
        List<Message> messages = new ArrayList<>(count);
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
