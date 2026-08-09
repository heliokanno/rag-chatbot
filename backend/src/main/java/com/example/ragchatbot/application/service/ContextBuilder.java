package com.example.ragchatbot.application.service;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Formata segmentos de texto recuperados em uma string de contexto estruturada para o LLM,
 * com atribuição de fonte (source attribution).
 *
 * Cada segmento é formatado com metadata (domain, category, source, similarity)
 * e o conteúdo do chunk. O contexto respeita um limite máximo de caracteres configurável.
 */
@Service
public class ContextBuilder {

    private static final Logger log = LoggerFactory.getLogger(ContextBuilder.class);

    private static final int DEFAULT_MAX_CONTEXT_CHARS = 4000;
    private static final String SEGMENT_SEPARATOR = "\n\n---\n\n";

    /**
     * Constrói uma string de contexto formatada a partir dos matches de embedding.
     *
     * @param matches  lista de EmbeddingMatch da busca vetorial (já ordenados por score desc)
     * @param maxChars limite máximo de caracteres para o contexto (null usa default 4000)
     * @return string de contexto formatada com source attribution, ou vazia se não houver matches
     */
    public String buildContext(List<EmbeddingMatch<TextSegment>> matches, Integer maxChars) {
        if (matches == null || matches.isEmpty()) {
            log.debug("Nenhum match fornecido para construir contexto");
            return "";
        }

        int effectiveMaxChars = maxChars != null && maxChars > 0 ? maxChars : DEFAULT_MAX_CONTEXT_CHARS;

        StringBuilder context = new StringBuilder();
        int segmentsIncluded = 0;

        for (EmbeddingMatch<TextSegment> match : matches) {
            String formattedSegment = formatSegment(match);

            // Calcula o tamanho que o segmento ocuparia (incluindo separador se não for o primeiro)
            int additionalLength = formattedSegment.length();
            if (context.length() > 0) {
                additionalLength += SEGMENT_SEPARATOR.length();
            }

            // Verifica se cabe no limite
            if (context.length() + additionalLength > effectiveMaxChars) {
                log.debug("Limite de caracteres atingido ({}/{}), {} segmentos incluídos de {} disponíveis",
                        context.length(), effectiveMaxChars, segmentsIncluded, matches.size());
                break;
            }

            // Adiciona separador entre segmentos
            if (context.length() > 0) {
                context.append(SEGMENT_SEPARATOR);
            }

            context.append(formattedSegment);
            segmentsIncluded++;
        }

        log.debug("Contexto construído: {} segmentos, {} caracteres", segmentsIncluded, context.length());
        return context.toString();
    }

    private String formatSegment(EmbeddingMatch<TextSegment> match) {
        TextSegment segment = match.embedded();
        String domain = segment.metadata().getString("domain");
        String category = segment.metadata().getString("category");
        String source = segment.metadata().getString("source");
        double score = match.score();
        String text = segment.text();

        // Valores padrão para metadata ausente
        String displayDomain = domain != null ? domain : "UNKNOWN";
        String displayCategory = category != null ? category : "GENERAL";
        String displaySource = source != null ? source : "unknown";

        return String.format("[%s / %s]\nSource: %s (similarity: %.2f)\n\n%s",
                displayDomain, displayCategory, displaySource, score, text);
    }
}
