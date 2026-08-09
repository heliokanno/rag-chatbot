package com.example.ragchatbot.domain;

/**
 * Tipos de fonte de documentos de conhecimento suportados pela plataforma.
 * Extensível — novos tipos podem ser adicionados sem alteração de schema.
 */
public enum KnowledgeSourceType {
    MARKDOWN,
    TXT,
    PDF,
    DOCX,
    SOURCE_CODE
}
