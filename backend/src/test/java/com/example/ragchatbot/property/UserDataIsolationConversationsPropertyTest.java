package com.example.ragchatbot.property;

import com.example.ragchatbot.application.dto.ConversationSummary;
import com.example.ragchatbot.domain.entity.Conversation;
import com.example.ragchatbot.domain.entity.Message;
import com.example.ragchatbot.domain.entity.MessageRole;
import com.example.ragchatbot.domain.entity.User;
import com.example.ragchatbot.infrastructure.persistence.ConversationRepository;
import com.example.ragchatbot.infrastructure.persistence.MessageRepository;
import com.example.ragchatbot.application.service.ConversationService;
import net.jqwik.api.*;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Property 3: User data isolation — conversations
 *
 * For any two distinct users A and B, when user A lists their conversations,
 * the result SHALL contain zero conversations belonging to user B, and vice versa.
 *
 * <p><b>Validates: Requirements 5.5, 6.4</b></p>
 */
@Tag("full-platform-upgrade")
class UserDataIsolationConversationsPropertyTest {

    private ConversationRepository conversationRepository;
    private MessageRepository messageRepository;
    private ConversationService conversationService;

    @BeforeProperty
    void setUp() {
        conversationRepository = mock(ConversationRepository.class);
        messageRepository = mock(MessageRepository.class);
        conversationService = new ConversationService(conversationRepository, messageRepository);
    }

    /**
     * For any two distinct users A and B, listing conversations for user A
     * returns ONLY conversations owned by user A and none owned by user B.
     */
    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void listConversationsNeverReturnsCrossUserData(
            @ForAll("distinctUserIdPairs") Long[] userIdPair,
            @ForAll("conversationCounts") int countA,
            @ForAll("conversationCounts") int countB) {

        Long userA = userIdPair[0];
        Long userB = userIdPair[1];

        // Create conversations owned by user A
        List<Conversation> conversationsA = createConversations(userA, countA);
        // Create conversations owned by user B
        List<Conversation> conversationsB = createConversations(userB, countB);

        Pageable pageable = PageRequest.of(0, 100);

        // Mock repository: return only user A's conversations when queried for user A
        when(conversationRepository.findByUserIdOrderByLastMessageAtDesc(eq(userA), any(Pageable.class)))
                .thenReturn(new PageImpl<>(conversationsA, pageable, conversationsA.size()));

        // Mock repository: return only user B's conversations when queried for user B
        when(conversationRepository.findByUserIdOrderByLastMessageAtDesc(eq(userB), any(Pageable.class)))
                .thenReturn(new PageImpl<>(conversationsB, pageable, conversationsB.size()));

        // Stub message preview lookup (needed by toConversationSummary)
        when(messageRepository.findFirstByConversationIdOrderByCreatedAtAsc(any(UUID.class)))
                .thenReturn(Optional.empty());

        // List conversations for user A
        Page<ConversationSummary> resultA = conversationService.listConversations(userA, pageable);

        // List conversations for user B
        Page<ConversationSummary> resultB = conversationService.listConversations(userB, pageable);

        // Verify user A's listing contains only their own conversations
        assertThat(resultA.getContent()).hasSize(countA);
        List<UUID> idsA = resultA.getContent().stream().map(ConversationSummary::id).toList();
        List<UUID> expectedIdsA = conversationsA.stream().map(Conversation::getId).toList();
        assertThat(idsA).containsExactlyElementsOf(expectedIdsA);

        // Verify user A's listing contains NONE of user B's conversations
        List<UUID> idsBOwned = conversationsB.stream().map(Conversation::getId).toList();
        if (!idsBOwned.isEmpty()) {
            assertThat(idsA).doesNotContainAnyElementsOf(idsBOwned);
        }

        // Verify user B's listing contains only their own conversations
        assertThat(resultB.getContent()).hasSize(countB);
        List<UUID> idsB = resultB.getContent().stream().map(ConversationSummary::id).toList();
        List<UUID> expectedIdsB = conversationsB.stream().map(Conversation::getId).toList();
        assertThat(idsB).containsExactlyElementsOf(expectedIdsB);

        // Verify user B's listing contains NONE of user A's conversations
        List<UUID> idsAOwned = conversationsA.stream().map(Conversation::getId).toList();
        if (!idsAOwned.isEmpty()) {
            assertThat(idsB).doesNotContainAnyElementsOf(idsAOwned);
        }
    }

    // --- Helper Methods ---

    private List<Conversation> createConversations(Long userId, int count) {
        List<Conversation> conversations = new ArrayList<>(count);
        User user = new User();
        user.setId(userId);
        user.setUsername("user_" + userId);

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

    // --- Generators ---

    @Provide
    Arbitrary<Long[]> distinctUserIdPairs() {
        return Arbitraries.longs().between(1L, 10_000L)
                .tuple2()
                .filter(tuple -> !tuple.get1().equals(tuple.get2()))
                .map(tuple -> new Long[]{tuple.get1(), tuple.get2()});
    }

    @Provide
    Arbitrary<Integer> conversationCounts() {
        return Arbitraries.integers().between(0, 10);
    }
}
