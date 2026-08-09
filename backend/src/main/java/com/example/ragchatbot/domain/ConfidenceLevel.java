package com.example.ragchatbot.domain;

/**
 * Nível de confiança da resposta gerada pelo LLM.
 * Classifica a resposta com base na origem da informação em relação ao contexto fornecido.
 */
public enum ConfidenceLevel {

    /**
     * Informação encontrada diretamente no contexto fornecido.
     */
    KNOWN,

    /**
     * Conclusão derivada a partir do contexto fornecido.
     */
    INFERENCE,

    /**
     * Proposta que vai além do que o contexto contém.
     */
    SUGGESTION,

    /**
     * Nenhuma informação relevante encontrada no contexto.
     */
    UNKNOWN
}
