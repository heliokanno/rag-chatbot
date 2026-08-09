package com.example.ragchatbot.infrastructure.config;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.store.embedding.EmbeddingStore;
import org.springframework.stereotype.Component;

import static dev.langchain4j.store.embedding.filter.MetadataFilterBuilder.metadataKey;

/**
 * Factory that creates user-scoped ContentRetriever instances.
 * Each retriever filters vector search results by user_id metadata,
 * ensuring data isolation between users.
 */
@Component
public class UserScopedContentRetrieverFactory {

    private final EmbeddingStore<TextSegment> embeddingStore;
    private final EmbeddingModel embeddingModel;
    private final RagProperties ragProperties;

    public UserScopedContentRetrieverFactory(EmbeddingStore<TextSegment> embeddingStore,
                                             EmbeddingModel embeddingModel,
                                             RagProperties ragProperties) {
        this.embeddingStore = embeddingStore;
        this.embeddingModel = embeddingModel;
        this.ragProperties = ragProperties;
    }

    /**
     * Creates a ContentRetriever scoped to a specific user.
     * Results are filtered by user_id metadata, returning up to {@code rag.top-k} segments
     * with a minimum similarity score of {@code rag.similarity-threshold}.
     *
     * @param userId the ID of the user to scope retrieval for
     * @return a ContentRetriever that only returns segments owned by the given user
     */
    public ContentRetriever createForUser(Long userId) {
        return EmbeddingStoreContentRetriever.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(embeddingModel)
                .maxResults(ragProperties.topK())
                .minScore(ragProperties.similarityThreshold())
                .filter(metadataKey("user_id").isEqualTo(userId.toString()))
                .build();
    }
}
