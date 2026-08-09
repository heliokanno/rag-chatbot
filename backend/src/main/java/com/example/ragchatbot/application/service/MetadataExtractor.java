package com.example.ragchatbot.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Constrói o mapa de metadata a ser armazenado junto a cada chunk no vector store.
 * Inclui campos obrigatórios (domain, category, source, sourceType, fileName, filePath, user_id, createdAt)
 * e campos opcionais quando fornecidos (version, branch, commit, module, package, class, method, language, project, documentType).
 */
@Service
public class MetadataExtractor {

    private static final Logger log = LoggerFactory.getLogger(MetadataExtractor.class);

    /**
     * Extrai metadata obrigatória e opcional para armazenamento no vector store.
     *
     * @param userId           ID do usuário proprietário do documento
     * @param filename         nome do arquivo original
     * @param filePath         caminho relativo do arquivo
     * @param domain           domínio de conhecimento (ex: DEVELOPMENT, PROJECT)
     * @param category         categoria dentro do domínio (ex: ARCHITECTURE)
     * @param sourceType       tipo da fonte (ex: MARKDOWN, PDF)
     * @param optionalMetadata campos opcionais adicionais (version, branch, commit, etc.)
     * @return mapa de metadata com todos os valores como String
     */
    public Map<String, String> extract(Long userId,
                                       String filename,
                                       String filePath,
                                       String domain,
                                       String category,
                                       String sourceType,
                                       Map<String, String> optionalMetadata) {

        Map<String, String> metadata = new LinkedHashMap<>();

        // Campos obrigatórios
        metadata.put("user_id", String.valueOf(userId));
        metadata.put("domain", domain);
        metadata.put("category", category);
        metadata.put("source", filename);
        metadata.put("source_type", sourceType);
        metadata.put("file_name", filename);
        metadata.put("file_path", filePath);
        metadata.put("created_at", Instant.now().toString());

        // Campos opcionais — incluídos apenas quando fornecidos
        if (optionalMetadata != null && !optionalMetadata.isEmpty()) {
            addIfPresent(metadata, optionalMetadata, "version");
            addIfPresent(metadata, optionalMetadata, "branch");
            addIfPresent(metadata, optionalMetadata, "commit");
            addIfPresent(metadata, optionalMetadata, "module");
            addIfPresent(metadata, optionalMetadata, "package");
            addIfPresent(metadata, optionalMetadata, "class");
            addIfPresent(metadata, optionalMetadata, "method");
            addIfPresent(metadata, optionalMetadata, "language");
            addIfPresent(metadata, optionalMetadata, "project");
            addIfPresent(metadata, optionalMetadata, "document_type");
        }

        log.debug("Metadata extracted for file '{}': {} fields", filename, metadata.size());

        return metadata;
    }

    private void addIfPresent(Map<String, String> metadata, Map<String, String> source, String key) {
        String value = source.get(key);
        if (value != null && !value.isBlank()) {
            metadata.put(key, value);
        }
    }
}
