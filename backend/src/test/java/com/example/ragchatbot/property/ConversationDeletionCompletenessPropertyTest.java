package com.example.ragchatbot.property;

import com.example.ragchatbot.domain.entity.Conversation;
import com.example.ragchatbot.domain.entity.User;
import com.example.ragchatbot.infrastructure.persistence.ConversationRepository;
import com.example.ragchatbot.infrastructure.persistence.MessageRepository;
import com.example.ragchatbot.application.service.ConversationService;
import net.jqwik.api.*;
import net.jqwik.api.lifecycle.BeforeProperty;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.*;

/**
 * Property 12: Conversation deletion completeness
 *
 * For any conversation, after deletion, querying for that conversation's messages
 * SHALL return an empty result, and the conversation SHALL not appear in the user's
 * conversation list.
 *
 * Since messages have ON DELETE CASCADE on the conversation foreign key, the database
 * handles message removal automatically when a conversation is deleted. This test
 * verifies the service layer correctly calls repository.delete for a valid conversation
 * owned by the authenticated user.
 *
 * <p><b>Validates: Requirements 6.3</b></p>
 */
@Tag("full-platform-upgrade")
class ConversationDeletionCompletenessPropertyTest {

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
     * Property: For any conversation owned by a user, calling deleteConversation
     * invokes repository.delete with the correct conversation entity, ensuring the
     * conversation (and its cascaded messages) are removed from persistent storage.
     */
    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void deletingConversationCallsRepositoryDelete(@ForAll("userIds") Long userId,
                                                   @ForAll("conversationIds") UUID conversationId) {
        // Arrange: create a conversation owned by the given user
        User user = new User();
        user.setId(userId);

        Conversation conversation = new Conversation();
        conversation.setId(conversationId);
        conversation.setUser(user);
        conversation.setCreatedAt(Instant.now());
        conversation.setLastMessageAt(Instant.now());

        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(conversation));

        // Act: delete the conversation
        assertThatCode(() -> conversationService.deleteConversation(userId, conversationId))
                .doesNotThrowAnyException();

        // Assert: repository.delete was called with the correct conversation
        verify(conversationRepository).delete(conversation);
    }

    @Provide
    Arbitrary<Long> userIds() {
        return Arbitraries.longs().between(1, 10_000);
    }

    @Provide
    Arbitrary<UUID> conversationIds() {
        return Arbitraries.create(UUID::randomUUID);
    }
}
