package com.example.ragchatbot.application.dto;

/**
 * Informações de uma fonte utilizada na resposta RAG.
 *
 * @param fileName   nome do arquivo fonte
 * @param domain     domínio de conhecimento (ex: PROJECT, DEVELOPMENT)
 * @param category   categoria do conhecimento (ex: ARCHITECTURE, BUSINESS_RULES)
 * @param sourceType tipo do documento fonte (ex: MARKDOWN, PDF)
 * @param filePath   caminho do arquivo (pode ser null)
 * @param similarity score de similaridade entre 0.0 e 1.0
 */
public record SourceInfo(
        String fileName,
        String domain,
        String category,
        String sourceType,
        String filePath,
        double similarity
) {
}
