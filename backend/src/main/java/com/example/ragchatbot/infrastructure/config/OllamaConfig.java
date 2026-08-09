package com.example.ragchatbot.infrastructure.config;

import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.ollama.OllamaEmbeddingModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for Ollama-based embedding model.
 * Replaces the local AllMiniLmL6V2EmbeddingModel with Ollama's nomic-embed-text.
 * ChatLanguageModel is already provided by langchain4j-ollama-spring-boot-starter.
 */
@Configuration
public class OllamaConfig {

    @Bean
    public EmbeddingModel embeddingModel(
            @Value("${ollama.base-url}") String baseUrl,
            @Value("${ollama.embedding-model}") String modelName) {
        return OllamaEmbeddingModel.builder()
                .baseUrl(baseUrl)
                .modelName(modelName)
                .build();
    }
}
