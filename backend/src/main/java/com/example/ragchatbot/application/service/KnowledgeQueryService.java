package com.example.ragchatbot.application.service;

import com.example.ragchatbot.application.dto.KnowledgeQueryRequest;
import com.example.ragchatbot.application.dto.KnowledgeQueryResponse;
import com.example.ragchatbot.application.dto.SourceInfo;
import com.example.ragchatbot.domain.ConfidenceLevel;
import com.example.ragchatbot.domain.exception.ServiceUnavailableException;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Orquestra o pipeline completo de query da Knowledge Platform:
 * KnowledgeRetriever → ContextBuilder → PromptBuilder → ChatLanguageModel → parse confidence → extract sources → response.
 */
@Service
public class KnowledgeQueryService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeQueryService.class);

    private static final Pattern CONFIDENCE_PATTERN = Pattern.compile(
            "^\\s*\\[(KNOWN|INFERENCE|SUGGESTION|UNKNOWN)]\\s*", Pattern.CASE_INSENSITIVE);

    private final KnowledgeRetriever knowledgeRetriever;
    private final ContextBuilder contextBuilder;
    private final PromptBuilder promptBuilder;
    private final ChatLanguageModel chatLanguageModel;

    public KnowledgeQueryService(KnowledgeRetriever knowledgeRetriever,
                                 ContextBuilder contextBuilder,
                                 PromptBuilder promptBuilder,
                                 ChatLanguageModel chatLanguageModel) {
        this.knowledgeRetriever = knowledgeRetriever;
        this.contextBuilder = contextBuilder;
        this.promptBuilder = promptBuilder;
        this.chatLanguageModel = chatLanguageModel;
    }

    /**
     * Executa o pipeline completo de query: retrieval → context → prompt → LLM → parse → response.
     *
     * @param userId  ID do usuário autenticado (para isolamento de dados)
     * @param request request contendo question, domains, categories e topK
     * @return resposta com answer, confidenceLevel e sources
     */
    public KnowledgeQueryResponse query(Long userId, KnowledgeQueryRequest request) {
        long queryStart = System.nanoTime();

        log.info("event=QUERY_RECEIVED userId={} domains={} categories={} topK={}",
                userId, request.domains(), request.categories(), request.topK());
        log.debug("event=QUERY_RECEIVED question={}", truncate(request.question()));

        // 1. Retrieval — busca vetorial com filtros
        List<EmbeddingMatch<TextSegment>> matches = knowledgeRetriever.retrieve(
                userId,
                request.question(),
                request.domains(),
                request.categories(),
                request.topK(),
                null
        );

        // 2. Context — formata segmentos para o LLM
        String context = contextBuilder.buildContext(matches, null);
        log.info("event=CONTEXT_BUILT contextLength={}", context.length());

        // 3. Prompt — monta prompt completo com system instructions
        String prompt = promptBuilder.buildPrompt(context, request.question());

        // 4. LLM — gera resposta
        log.info("event=LLM_REQUEST_STARTED userId={}", userId);
        long llmStart = System.nanoTime();

        String llmResponse = callLlm(prompt);

        long llmLatencyMs = (System.nanoTime() - llmStart) / 1_000_000;

        // 5. Parse confidence level
        ConfidenceLevel confidenceLevel = parseConfidenceLevel(llmResponse);
        String answer = removeConfidencePrefix(llmResponse);

        // 6. Extract sources
        List<SourceInfo> sources = extractSources(matches);

        long totalLatencyMs = (System.nanoTime() - queryStart) / 1_000_000;
        log.info("event=LLM_RESPONSE_RECEIVED confidenceLevel={} llmLatencyMs={} totalLatencyMs={}",
                confidenceLevel, llmLatencyMs, totalLatencyMs);

        return new KnowledgeQueryResponse(answer, confidenceLevel.name(), sources);
    }

    private String callLlm(String prompt) {
        try {
            return chatLanguageModel.generate(prompt);
        } catch (Exception e) {
            log.error("Falha ao chamar o LLM: {}", e.getMessage(), e);
            throw new ServiceUnavailableException("LLM service is unavailable: " + e.getMessage());
        }
    }

    /**
     * Extrai o nível de confiança do prefixo da resposta do LLM.
     * Se não encontrar prefixo válido, retorna UNKNOWN.
     */
    private ConfidenceLevel parseConfidenceLevel(String response) {
        if (response == null || response.isBlank()) {
            return ConfidenceLevel.UNKNOWN;
        }

        Matcher matcher = CONFIDENCE_PATTERN.matcher(response);
        if (matcher.find()) {
            String level = matcher.group(1).toUpperCase();
            try {
                return ConfidenceLevel.valueOf(level);
            } catch (IllegalArgumentException e) {
                return ConfidenceLevel.UNKNOWN;
            }
        }

        return ConfidenceLevel.UNKNOWN;
    }

    /**
     * Remove o prefixo de confidence level da resposta, retornando apenas o conteúdo.
     */
    private String removeConfidencePrefix(String response) {
        if (response == null || response.isBlank()) {
            return "";
        }

        Matcher matcher = CONFIDENCE_PATTERN.matcher(response);
        if (matcher.find()) {
            return response.substring(matcher.end()).trim();
        }

        return response.trim();
    }

    /**
     * Extrai informações de fonte a partir dos matches de embedding.
     * Deduplica por fileName.
     */
    private List<SourceInfo> extractSources(List<EmbeddingMatch<TextSegment>> matches) {
        return matches.stream()
                .map(match -> new SourceInfo(
                        match.embedded().metadata().getString("source"),
                        match.embedded().metadata().getString("domain"),
                        match.embedded().metadata().getString("category"),
                        match.embedded().metadata().getString("source_type"),
                        match.embedded().metadata().getString("file_path"),
                        match.score()
                ))
                .distinct()
                .toList();
    }

    private String truncate(String text) {
        if (text == null) {
            return "";
        }
        return text.length() > 80 ? text.substring(0, 80) + "..." : text;
    }
}
