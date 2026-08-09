package com.example.ragchatbot.domain;

/**
 * Categorias de conhecimento suportadas pela plataforma.
 * Abrange categorias dos domínios PROJECT e DEVELOPMENT.
 * Extensível — novas categorias podem ser adicionadas sem alteração de schema.
 */
public enum KnowledgeCategory {

    // PROJECT domain
    REQUIREMENTS,
    BUSINESS_RULES,
    USE_CASES,
    DOMAIN,
    FEATURES,
    WORKFLOWS,
    INTEGRATIONS,
    API,
    DATA_MODEL,

    // DEVELOPMENT domain
    ARCHITECTURE,
    SPECIFICATIONS,
    TECHNICAL_DECISIONS,
    SOURCE_CODE,
    DATABASE,
    MIGRATIONS,
    TESTS,
    INFRASTRUCTURE,
    CI_CD,
    DOCUMENTATION,
    GUIDELINES,
    CONFIGURATION
}
