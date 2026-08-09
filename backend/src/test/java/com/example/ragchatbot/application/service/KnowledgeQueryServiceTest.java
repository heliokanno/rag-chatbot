package com.example.ragchatbot.application.service;

import com.example.ragchatbot.application.dto.KnowledgeQueryRequest;
import com.example.ragchatbot.application.dto.KnowledgeQueryResponse;
import com.example.ragchatbot.application.dto.SourceInfo;
import com.example.ragchatbot.domain.ConfidenceLevel;
import com.example.ragchatbot.domain.exception.ServiceUnavailableException;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KnowledgeQueryServiceTest {

    @Mock
    private KnowledgeRetriever knowledgeRetriever;

    @Mock
    private ContextBuilder contextBuilder;

    @Mock
    private PromptBuilder promptBuilder;

    @Mock
    private ChatLanguageModel chatLanguageModel;

    private KnowledgeQueryService knowledgeQueryService;

    @BeforeEach
    void setUp() {
        knowledgeQueryService = new KnowledgeQueryService(
                knowledgeRetriever, contextBuilder, promptBuilder, chatLanguageModel);
    }

    @Test
    @DisplayName("Deve orquestrar pipeline completo e retornar resposta com confidence KNOWN")
    void shouldOrchestrateFullPipelineWithKnownConfidence() {
        Long userId = 1L;
        KnowledgeQueryRequest request = new KnowledgeQueryRequest(
                "What is the architecture?", List.of("DEVELOPMENT"), List.of("ARCHITECTURE"), 5);

        List<EmbeddingMatch<TextSegment>> matches = List.of(
                createMatch("architecture.md", "DEVELOPMENT", "ARCHITECTURE", "MARKDOWN", "docs/arch.md", 0.92));

        when(knowledgeRetriever.retrieve(eq(userId), eq("What is the architecture?"),
                eq(List.of("DEVELOPMENT")), eq(List.of("ARCHITECTURE")), eq(5), isNull()))
                .thenReturn(matches);
        when(contextBuilder.buildContext(eq(matches), isNull())).thenReturn("formatted context");
        when(promptBuilder.buildPrompt("formatted context", "What is the architecture?")).thenReturn("full prompt");
        when(chatLanguageModel.generate("full prompt")).thenReturn("[KNOWN] The architecture uses Clean Architecture.");

        KnowledgeQueryResponse response = knowledgeQueryService.query(userId, request);

        assertEquals("The architecture uses Clean Architecture.", response.answer());
        assertEquals("KNOWN", response.confidenceLevel());
        assertEquals(1, response.sources().size());
        assertEquals("architecture.md", response.sources().get(0).fileName());
        assertEquals(0.92, response.sources().get(0).similarity());
    }

    @Test
    @DisplayName("Deve retornar confidence INFERENCE quando LLM responde com esse prefixo")
    void shouldReturnInferenceConfidence() {
        Long userId = 1L;
        KnowledgeQueryRequest request = new KnowledgeQueryRequest("How does auth work?", null, null, null);

        when(knowledgeRetriever.retrieve(eq(userId), anyString(), isNull(), isNull(), isNull(), isNull()))
                .thenReturn(Collections.emptyList());
        when(contextBuilder.buildContext(eq(Collections.emptyList()), isNull())).thenReturn("");
        when(promptBuilder.buildPrompt("", "How does auth work?")).thenReturn("prompt");
        when(chatLanguageModel.generate("prompt")).thenReturn("[INFERENCE] Based on the context, auth uses JWT.");

        KnowledgeQueryResponse response = knowledgeQueryService.query(userId, request);

        assertEquals("Based on the context, auth uses JWT.", response.answer());
        assertEquals("INFERENCE", response.confidenceLevel());
    }

    @Test
    @DisplayName("Deve retornar confidence SUGGESTION quando LLM responde com esse prefixo")
    void shouldReturnSuggestionConfidence() {
        Long userId = 2L;
        KnowledgeQueryRequest request = new KnowledgeQueryRequest("Should I use Redis?", null, null, null);

        when(knowledgeRetriever.retrieve(eq(userId), anyString(), isNull(), isNull(), isNull(), isNull()))
                .thenReturn(Collections.emptyList());
        when(contextBuilder.buildContext(any(), isNull())).thenReturn("");
        when(promptBuilder.buildPrompt(anyString(), anyString())).thenReturn("prompt");
        when(chatLanguageModel.generate("prompt")).thenReturn("[SUGGESTION] Consider using Redis for caching.");

        KnowledgeQueryResponse response = knowledgeQueryService.query(userId, request);

        assertEquals("Consider using Redis for caching.", response.answer());
        assertEquals("SUGGESTION", response.confidenceLevel());
    }

    @Test
    @DisplayName("Deve retornar confidence UNKNOWN quando LLM não inclui prefixo")
    void shouldReturnUnknownWhenNoPrefixFound() {
        Long userId = 1L;
        KnowledgeQueryRequest request = new KnowledgeQueryRequest("Random question", null, null, null);

        when(knowledgeRetriever.retrieve(eq(userId), anyString(), isNull(), isNull(), isNull(), isNull()))
                .thenReturn(Collections.emptyList());
        when(contextBuilder.buildContext(any(), isNull())).thenReturn("");
        when(promptBuilder.buildPrompt(anyString(), anyString())).thenReturn("prompt");
        when(chatLanguageModel.generate("prompt")).thenReturn("Response without confidence prefix.");

        KnowledgeQueryResponse response = knowledgeQueryService.query(userId, request);

        assertEquals("Response without confidence prefix.", response.answer());
        assertEquals("UNKNOWN", response.confidenceLevel());
    }

    @Test
    @DisplayName("Deve lançar ServiceUnavailableException quando LLM falha")
    void shouldThrowServiceUnavailableWhenLlmFails() {
        Long userId = 1L;
        KnowledgeQueryRequest request = new KnowledgeQueryRequest("Any question", null, null, null);

        when(knowledgeRetriever.retrieve(eq(userId), anyString(), isNull(), isNull(), isNull(), isNull()))
                .thenReturn(Collections.emptyList());
        when(contextBuilder.buildContext(any(), isNull())).thenReturn("");
        when(promptBuilder.buildPrompt(anyString(), anyString())).thenReturn("prompt");
        when(chatLanguageModel.generate("prompt")).thenThrow(new RuntimeException("Connection refused"));

        assertThrows(ServiceUnavailableException.class,
                () -> knowledgeQueryService.query(userId, request));
    }

    @Test
    @DisplayName("Deve extrair múltiplas sources dos matches")
    void shouldExtractMultipleSourcesFromMatches() {
        Long userId = 1L;
        KnowledgeQueryRequest request = new KnowledgeQueryRequest("question", null, null, null);

        List<EmbeddingMatch<TextSegment>> matches = List.of(
                createMatch("file1.md", "DEVELOPMENT", "ARCHITECTURE", "MARKDOWN", "docs/file1.md", 0.95),
                createMatch("file2.md", "PROJECT", "REQUIREMENTS", "MARKDOWN", "docs/file2.md", 0.88));

        when(knowledgeRetriever.retrieve(eq(userId), anyString(), isNull(), isNull(), isNull(), isNull()))
                .thenReturn(matches);
        when(contextBuilder.buildContext(eq(matches), isNull())).thenReturn("context");
        when(promptBuilder.buildPrompt(anyString(), anyString())).thenReturn("prompt");
        when(chatLanguageModel.generate("prompt")).thenReturn("[KNOWN] Answer based on both files.");

        KnowledgeQueryResponse response = knowledgeQueryService.query(userId, request);

        assertEquals(2, response.sources().size());
        assertEquals("file1.md", response.sources().get(0).fileName());
        assertEquals("DEVELOPMENT", response.sources().get(0).domain());
        assertEquals("ARCHITECTURE", response.sources().get(0).category());
        assertEquals("MARKDOWN", response.sources().get(0).sourceType());
        assertEquals("docs/file1.md", response.sources().get(0).filePath());
        assertEquals(0.95, response.sources().get(0).similarity());

        assertEquals("file2.md", response.sources().get(1).fileName());
        assertEquals(0.88, response.sources().get(1).similarity());
    }

    @Test
    @DisplayName("Deve retornar sources vazio quando não há matches")
    void shouldReturnEmptySourcesWhenNoMatches() {
        Long userId = 1L;
        KnowledgeQueryRequest request = new KnowledgeQueryRequest("question", null, null, null);

        when(knowledgeRetriever.retrieve(eq(userId), anyString(), isNull(), isNull(), isNull(), isNull()))
                .thenReturn(Collections.emptyList());
        when(contextBuilder.buildContext(eq(Collections.emptyList()), isNull())).thenReturn("");
        when(promptBuilder.buildPrompt(anyString(), anyString())).thenReturn("prompt");
        when(chatLanguageModel.generate("prompt")).thenReturn("[UNKNOWN] No information found.");

        KnowledgeQueryResponse response = knowledgeQueryService.query(userId, request);

        assertTrue(response.sources().isEmpty());
    }

    @Test
    @DisplayName("Deve tratar confidence level case-insensitive")
    void shouldHandleConfidenceLevelCaseInsensitive() {
        Long userId = 1L;
        KnowledgeQueryRequest request = new KnowledgeQueryRequest("question", null, null, null);

        when(knowledgeRetriever.retrieve(eq(userId), anyString(), isNull(), isNull(), isNull(), isNull()))
                .thenReturn(Collections.emptyList());
        when(contextBuilder.buildContext(any(), isNull())).thenReturn("");
        when(promptBuilder.buildPrompt(anyString(), anyString())).thenReturn("prompt");
        when(chatLanguageModel.generate("prompt")).thenReturn("[known] Answer in lowercase prefix.");

        KnowledgeQueryResponse response = knowledgeQueryService.query(userId, request);

        assertEquals("KNOWN", response.confidenceLevel());
        assertEquals("Answer in lowercase prefix.", response.answer());
    }

    private EmbeddingMatch<TextSegment> createMatch(String source, String domain, String category,
                                                     String sourceType, String filePath, double score) {
        Metadata metadata = new Metadata();
        metadata.put("source", source);
        metadata.put("domain", domain);
        metadata.put("category", category);
        metadata.put("source_type", sourceType);
        metadata.put("file_path", filePath);
        TextSegment segment = TextSegment.from("chunk content from " + source, metadata);
        return new EmbeddingMatch<>(score, "embedding-id", null, segment);
    }
}
