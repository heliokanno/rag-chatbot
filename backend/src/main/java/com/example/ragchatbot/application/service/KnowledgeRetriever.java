package com.example.ragchatbot.application.service;

import com.example.ragchatbot.infrastructure.config.RagProperties;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingSearchResult;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.filter.Filter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;

import static dev.langchain4j.store.embedding.filter.MetadataFilterBuilder.metadataKey;

/**
 * Realiza busca vetorial no knowledgeEmbeddingStore com filtros de metadata.
 * Filtra por user_id (obrigatório), domain, category, sourceType e project (opcionais).
 * Retorna segmentos com score de similaridade.
 *
 * Arquitetura preparada para futura adição de Hybrid Search (vector + keyword).
 */
@Service
public class KnowledgeRetriever {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeRetriever.class);

    private final EmbeddingStore<TextSegment> knowledgeEmbeddingStore;
    private final EmbeddingModel embeddingModel;
    private final RagProperties ragProperties;

    public KnowledgeRetriever(@Qualifier("knowledgeEmbeddingStore") EmbeddingStore<TextSegment> knowledgeEmbeddingStore,
                              EmbeddingModel embeddingModel,
                              RagProperties ragProperties) {
        this.knowledgeEmbeddingStore = knowledgeEmbeddingStore;
        this.embeddingModel = embeddingModel;
        this.ragProperties = ragProperties;
    }

    /**
     * Realiza busca vetorial com filtros de metadata.
     *
     * @param userId              ID do usuário (filtro obrigatório para isolamento de dados)
     * @param query               texto da consulta a ser embeddado
     * @param domains             lista de domínios para filtrar (opcional)
     * @param categories          lista de categorias para filtrar (opcional)
     * @param topK                número máximo de resultados (null usa default de RagProperties)
     * @param similarityThreshold score mínimo de similaridade (null usa default de RagProperties)
     * @return lista de matches com scores de similaridade
     */
    public List<EmbeddingMatch<TextSegment>> retrieve(Long userId,
                                                      String query,
                                                      List<String> domains,
                                                      List<String> categories,
                                                      Integer topK,
                                                      Double similarityThreshold) {

        int effectiveTopK = topK != null ? topK : ragProperties.topK();
        double effectiveThreshold = similarityThreshold != null ? similarityThreshold : ragProperties.similarityThreshold();

        log.debug("Retrieval iniciado: userId={}, query={}, topK={}, threshold={}, domains={}, categories={}",
                userId, truncate(query), effectiveTopK, effectiveThreshold, domains, categories);

        // 1. Embed the query text
        Embedding queryEmbedding = embeddingModel.embed(query).content();
        log.info("event=EMBEDDING_CREATED userId={} dimensions={}", userId, queryEmbedding.vector().length);

        // 2. Build metadata filter — user_id é sempre aplicado
        Filter filter = metadataKey("user_id").isEqualTo(String.valueOf(userId));

        if (domains != null && !domains.isEmpty()) {
            filter = Filter.and(filter, metadataKey("domain").isIn(domains));
        }

        if (categories != null && !categories.isEmpty()) {
            filter = Filter.and(filter, metadataKey("category").isIn(categories));
        }

        // 3. Search with EmbeddingSearchRequest
        EmbeddingSearchRequest request = EmbeddingSearchRequest.builder()
                .queryEmbedding(queryEmbedding)
                .maxResults(effectiveTopK)
                .minScore(effectiveThreshold)
                .filter(filter)
                .build();

        log.info("event=VECTOR_SEARCH_STARTED userId={} topK={} threshold={}", userId, effectiveTopK, effectiveThreshold);
        long searchStart = System.nanoTime();

        EmbeddingSearchResult<TextSegment> result = knowledgeEmbeddingStore.search(request);
        List<EmbeddingMatch<TextSegment>> matches = result.matches();

        long retrievalLatencyMs = (System.nanoTime() - searchStart) / 1_000_000;
        double topScore = matches.isEmpty() ? 0.0 : matches.get(0).score();

        log.info("event=DOCUMENTS_RETRIEVED count={} topScore={} retrievalLatencyMs={}",
                matches.size(), topScore, retrievalLatencyMs);

        // 4. Return matches with scores
        return matches;
    }

    private String truncate(String text) {
        if (text == null) {
            return "";
        }
        return text.length() > 80 ? text.substring(0, 80) + "..." : text;
    }
}
