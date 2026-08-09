package com.example.ragchatbot.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Monta o prompt completo para o LLM, assemblando: SYSTEM INSTRUCTIONS + CONTEXT + QUESTION.
 * Inclui guidelines anti-hallucination parametrizáveis.
 * Genérico — não acoplado a linguagem ou domínio específico.
 */
@Service
public class PromptBuilder {

    private static final Logger log = LoggerFactory.getLogger(PromptBuilder.class);

    private static final String DEFAULT_SYSTEM_PROMPT = """
            You are an AI assistant for software development.
            Answer questions using ONLY the provided context when available.
            
            CONFIDENCE GUIDELINES:
            - KNOWN: Information found directly in the provided context.
            - INFERENCE: Conclusion derived from the context.
            - SUGGESTION: Proposal beyond what the context contains.
            - UNKNOWN: No relevant information found.
            
            Always start your response with [KNOWN], [INFERENCE], [SUGGESTION], or [UNKNOWN].
            Always cite sources when using context information.
            Never invent information not present in the context.
            If documents contain conflicting information, highlight the conflict.
            """;

    /**
     * Monta o prompt completo com system instructions, contexto e pergunta do usuário.
     *
     * @param context  contexto formatado pelo ContextBuilder (pode ser vazio ou null)
     * @param question pergunta do usuário
     * @return prompt assemblado pronto para envio ao LLM
     */
    public String buildPrompt(String context, String question) {
        String systemPrompt = getSystemPrompt();

        String prompt;
        if (context == null || context.isBlank()) {
            prompt = systemPrompt + "\n"
                    + "No relevant context was found in the knowledge base for this question.\n\n"
                    + "QUESTION:\n"
                    + question;
            log.debug("Prompt construído sem contexto para a pergunta: {}", truncate(question));
        } else {
            prompt = systemPrompt + "\n"
                    + "CONTEXT:\n"
                    + context + "\n\n"
                    + "QUESTION:\n"
                    + question;
            log.debug("Prompt construído com contexto ({} chars) para a pergunta: {}",
                    context.length(), truncate(question));
        }

        return prompt;
    }

    /**
     * Retorna o system prompt com guidelines anti-hallucination.
     * Pode ser sobrescrito ou parametrizado no futuro.
     */
    public String getSystemPrompt() {
        return DEFAULT_SYSTEM_PROMPT;
    }

    private String truncate(String text) {
        if (text == null) {
            return "";
        }
        return text.length() > 80 ? text.substring(0, 80) + "..." : text;
    }
}
