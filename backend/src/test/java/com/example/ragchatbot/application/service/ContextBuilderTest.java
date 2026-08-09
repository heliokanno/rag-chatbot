package com.example.ragchatbot.application.service;

import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ContextBuilderTest {

    private ContextBuilder contextBuilder;

    @BeforeEach
    void setUp() {
        contextBuilder = new ContextBuilder();
    }

    @Test
    @DisplayName("Deve retornar string vazia quando lista de matches é null")
    void shouldReturnEmptyStringWhenMatchesIsNull() {
        String result = contextBuilder.buildContext(null, null);
        assertEquals("", result);
    }

    @Test
    @DisplayName("Deve retornar string vazia quando lista de matches está vazia")
    void shouldReturnEmptyStringWhenMatchesIsEmpty() {
        String result = contextBuilder.buildContext(Collections.emptyList(), null);
        assertEquals("", result);
    }

    @Test
    @DisplayName("Deve formatar um único segmento com source attribution")
    void shouldFormatSingleSegmentWithSourceAttribution() {
        EmbeddingMatch<TextSegment> match = createMatch("DEVELOPMENT", "ARCHITECTURE", "architecture.md", 0.91, "Content of the chunk");

        String result = contextBuilder.buildContext(List.of(match), null);

        assertTrue(result.contains("[DEVELOPMENT / ARCHITECTURE]"));
        assertTrue(result.contains("Source: architecture.md (similarity: 0.91)"));
        assertTrue(result.contains("Content of the chunk"));
    }

    @Test
    @DisplayName("Deve formatar múltiplos segmentos separados por ---")
    void shouldFormatMultipleSegmentsWithSeparator() {
        EmbeddingMatch<TextSegment> match1 = createMatch("DEVELOPMENT", "ARCHITECTURE", "architecture.md", 0.91, "First chunk");
        EmbeddingMatch<TextSegment> match2 = createMatch("PROJECT", "BUSINESS_RULES", "rules.md", 0.85, "Second chunk");

        String result = contextBuilder.buildContext(List.of(match1, match2), null);

        assertTrue(result.contains("[DEVELOPMENT / ARCHITECTURE]"));
        assertTrue(result.contains("[PROJECT / BUSINESS_RULES]"));
        assertTrue(result.contains("---"));
        assertTrue(result.contains("First chunk"));
        assertTrue(result.contains("Second chunk"));
    }

    @Test
    @DisplayName("Deve respeitar limite máximo de caracteres")
    void shouldRespectMaxCharsLimit() {
        String longContent = "A".repeat(300);
        EmbeddingMatch<TextSegment> match1 = createMatch("DEVELOPMENT", "ARCHITECTURE", "file1.md", 0.95, longContent);
        EmbeddingMatch<TextSegment> match2 = createMatch("PROJECT", "REQUIREMENTS", "file2.md", 0.90, longContent);
        EmbeddingMatch<TextSegment> match3 = createMatch("PROJECT", "BUSINESS_RULES", "file3.md", 0.85, longContent);

        // Com limite de 500 caracteres, deve incluir no máximo 1 segmento (cada um tem ~350+ chars)
        String result = contextBuilder.buildContext(List.of(match1, match2, match3), 500);

        assertTrue(result.length() <= 500);
        assertTrue(result.contains("file1.md"));
        assertFalse(result.contains("file2.md"));
    }

    @Test
    @DisplayName("Deve usar default de 4000 caracteres quando maxChars é null")
    void shouldUseDefaultMaxCharsWhenNull() {
        String content = "A".repeat(200);
        EmbeddingMatch<TextSegment> match1 = createMatch("DEVELOPMENT", "ARCHITECTURE", "file1.md", 0.95, content);
        EmbeddingMatch<TextSegment> match2 = createMatch("PROJECT", "REQUIREMENTS", "file2.md", 0.90, content);

        String result = contextBuilder.buildContext(List.of(match1, match2), null);

        // Ambos devem caber no default de 4000 chars
        assertTrue(result.contains("file1.md"));
        assertTrue(result.contains("file2.md"));
        assertTrue(result.length() <= 4000);
    }

    @Test
    @DisplayName("Deve tratar metadata ausente com valores padrão")
    void shouldHandleMissingMetadataWithDefaults() {
        Metadata metadata = new Metadata();
        TextSegment segment = TextSegment.from("Content without metadata", metadata);
        EmbeddingMatch<TextSegment> match = new EmbeddingMatch<>(0.75, "id-1", null, segment);

        String result = contextBuilder.buildContext(List.of(match), null);

        assertTrue(result.contains("[UNKNOWN / GENERAL]"));
        assertTrue(result.contains("Source: unknown (similarity: 0.75)"));
        assertTrue(result.contains("Content without metadata"));
    }

    @Test
    @DisplayName("Deve formatar score com duas casas decimais")
    void shouldFormatScoreWithTwoDecimalPlaces() {
        EmbeddingMatch<TextSegment> match = createMatch("DEVELOPMENT", "SOURCE_CODE", "Main.java", 0.8765, "code here");

        String result = contextBuilder.buildContext(List.of(match), null);

        assertTrue(result.contains("similarity: 0.88"));
    }

    @Test
    @DisplayName("Deve ignorar maxChars zero ou negativo e usar default")
    void shouldIgnoreZeroOrNegativeMaxCharsAndUseDefault() {
        EmbeddingMatch<TextSegment> match = createMatch("DEVELOPMENT", "ARCHITECTURE", "file.md", 0.90, "Content");

        String resultZero = contextBuilder.buildContext(List.of(match), 0);
        String resultNegative = contextBuilder.buildContext(List.of(match), -1);

        assertFalse(resultZero.isEmpty());
        assertFalse(resultNegative.isEmpty());
    }

    private EmbeddingMatch<TextSegment> createMatch(String domain, String category, String source, double score, String text) {
        Metadata metadata = new Metadata();
        metadata.put("domain", domain);
        metadata.put("category", category);
        metadata.put("source", source);
        TextSegment segment = TextSegment.from(text, metadata);
        return new EmbeddingMatch<>(score, "embedding-id", null, segment);
    }
}
