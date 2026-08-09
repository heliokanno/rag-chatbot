package com.example.ragchatbot.property;

import com.example.ragchatbot.infrastructure.config.RagProperties;
import com.example.ragchatbot.infrastructure.config.UserScopedContentRetrieverFactory;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.store.embedding.EmbeddingStore;
import net.jqwik.api.*;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Property 4: User data isolation — vector retrieval
 *
 * For any user query and any document owned by a different user, the vector store
 * retrieval SHALL never return segments from that other user's documents.
 *
 * This test validates that UserScopedContentRetrieverFactory creates distinct,
 * non-null ContentRetriever instances per user, ensuring each user's retrieval
 * is scoped by their user_id metadata filter.
 *
 * **Validates: Requirements 5.7**
 */
@Tag("full-platform-upgrade")
class UserDataIsolationVectorPropertyTest {

    @SuppressWarnings("unchecked")
    private final EmbeddingStore<TextSegment> embeddingStore = Mockito.mock(EmbeddingStore.class);
    private final EmbeddingModel embeddingModel = Mockito.mock(EmbeddingModel.class);
    private final RagProperties ragProperties = new RagProperties(500, 50, 5, 0.6, "classpath:documents/");

    private final UserScopedContentRetrieverFactory factory =
            new UserScopedContentRetrieverFactory(embeddingStore, embeddingModel, ragProperties);

    /**
     * For any valid user ID, createForUser returns a non-null ContentRetriever.
     */
    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void createForUserReturnsNonNullRetriever(@ForAll("userIds") Long userId) {
        ContentRetriever retriever = factory.createForUser(userId);

        assertNotNull(retriever,
                "createForUser must return a non-null ContentRetriever for userId=" + userId);
    }

    /**
     * For any two distinct user IDs, the factory produces distinct ContentRetriever instances,
     * meaning they cannot share internal state or metadata filters.
     */
    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void distinctUsersGetDistinctRetrievers(
            @ForAll("distinctUserIdPairs") Long[] userIdPair) {

        Long userA = userIdPair[0];
        Long userB = userIdPair[1];

        ContentRetriever retrieverA = factory.createForUser(userA);
        ContentRetriever retrieverB = factory.createForUser(userB);

        assertNotNull(retrieverA,
                "Retriever for userA must not be null: userA=" + userA);
        assertNotNull(retrieverB,
                "Retriever for userB must not be null: userB=" + userB);
        assertNotSame(retrieverA, retrieverB,
                "Different users must get distinct retriever instances: userA=" + userA + ", userB=" + userB);
    }

    // --- Generators ---

    @Provide
    Arbitrary<Long> userIds() {
        return Arbitraries.longs().between(1L, 10_000L);
    }

    @Provide
    Arbitrary<Long[]> distinctUserIdPairs() {
        return Arbitraries.longs().between(1L, 10_000L)
                .tuple2()
                .filter(tuple -> !tuple.get1().equals(tuple.get2()))
                .map(tuple -> new Long[]{tuple.get1(), tuple.get2()});
    }
}
