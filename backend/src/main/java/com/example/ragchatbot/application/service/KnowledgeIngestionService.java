package com.example.ragchatbot.application.service;

import com.example.ragchatbot.application.dto.KnowledgeIngestResponse;
import com.example.ragchatbot.domain.entity.KnowledgeDocument;
import com.example.ragchatbot.domain.entity.User;
import com.example.ragchatbot.domain.exception.UnprocessableFileException;
import com.example.ragchatbot.domain.exception.ValidationException;
import com.example.ragchatbot.infrastructure.config.RagProperties;
import com.example.ragchatbot.infrastructure.persistence.KnowledgeDocumentRepository;
import com.example.ragchatbot.infrastructure.persistence.UserRepository;
import dev.langchain4j.data.document.DocumentParser;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.document.parser.apache.tika.ApacheTikaDocumentParser;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static dev.langchain4j.store.embedding.filter.MetadataFilterBuilder.metadataKey;

/**
 * Orquestra o pipeline completo de ingestão de conhecimento:
 * parse → metadata extraction → chunking → embedding → store.
 * Inclui deduplicação por user_id + filename + domain + category.
 */
@Service
public class KnowledgeIngestionService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeIngestionService.class);

    private final EmbeddingStore<TextSegment> knowledgeEmbeddingStore;
    private final EmbeddingModel embeddingModel;
    private final MetadataExtractor metadataExtractor;
    private final DocumentChunker documentChunker;
    private final KnowledgeDocumentRepository knowledgeDocumentRepository;
    private final UserRepository userRepository;
    private final RagProperties ragProperties;

    public KnowledgeIngestionService(@Qualifier("knowledgeEmbeddingStore") EmbeddingStore<TextSegment> knowledgeEmbeddingStore,
                                     EmbeddingModel embeddingModel,
                                     MetadataExtractor metadataExtractor,
                                     DocumentChunker documentChunker,
                                     KnowledgeDocumentRepository knowledgeDocumentRepository,
                                     UserRepository userRepository,
                                     RagProperties ragProperties) {
        this.knowledgeEmbeddingStore = knowledgeEmbeddingStore;
        this.embeddingModel = embeddingModel;
        this.metadataExtractor = metadataExtractor;
        this.documentChunker = documentChunker;
        this.knowledgeDocumentRepository = knowledgeDocumentRepository;
        this.userRepository = userRepository;
        this.ragProperties = ragProperties;
    }

    /**
     * Ingestão completa de um documento de conhecimento.
     *
     * @param userId           ID do usuário proprietário
     * @param file             arquivo multipart enviado
     * @param domain           domínio de conhecimento (ex: DEVELOPMENT, PROJECT)
     * @param category         categoria (ex: ARCHITECTURE, BUSINESS_RULES)
     * @param sourceType       tipo da fonte (ex: MARKDOWN, PDF)
     * @param filePath         caminho relativo do arquivo (pode ser null)
     * @param optionalMetadata campos opcionais adicionais
     * @return resposta com ID do documento, segmentCount, domain, category e sourceType
     */
    public KnowledgeIngestResponse ingest(Long userId, MultipartFile file,
                                          String domain, String category, String sourceType,
                                          String filePath, Map<String, String> optionalMetadata) {

        String filename = file.getOriginalFilename();
        if (filename == null || filename.isBlank()) {
            throw new ValidationException("Filename must not be empty");
        }

        log.info("event=INGEST_RECEIVED userId={} filename={} domain={} category={} sourceType={}",
                userId, filename, domain, category, sourceType);

        // 1. Parse document (Apache Tika)
        String extractedText = parseDocument(file);

        log.info("event=DOCUMENT_PARSED filename={} textLength={}",
                filename, extractedText.length());

        // 2. Extract metadata using MetadataExtractor
        Map<String, String> metadataMap = metadataExtractor.extract(
                userId, filename, filePath, domain, category, sourceType, optionalMetadata);

        // 3. Chunk using DocumentChunker
        Metadata segmentMetadata = buildSegmentMetadata(metadataMap);
        long chunkingStart = System.currentTimeMillis();
        List<TextSegment> segments = documentChunker.chunk(extractedText, segmentMetadata);
        long chunkingLatencyMs = System.currentTimeMillis() - chunkingStart;

        log.info("event=CHUNKS_CREATED filename={} segmentCount={} chunkSize={} chunkOverlap={} chunkingLatencyMs={}",
                filename, segments.size(), ragProperties.chunkSize(), ragProperties.chunkOverlap(), chunkingLatencyMs);

        // 4. Handle deduplication
        Optional<KnowledgeDocument> existingDoc = knowledgeDocumentRepository
                .findByUserIdAndFilenameAndDomainAndCategory(userId, filename, domain, category);

        if (existingDoc.isPresent()) {
            log.info("event=DEDUPLICATION_TRIGGERED userId={} filename={} domain={} category={}",
                    userId, filename, domain, category);
            removeOldEmbeddings(userId, filename);
        }

        // 5. Embed all segments
        List<Embedding> embeddings = embeddingModel.embedAll(segments).content();

        // 6. Store embeddings in knowledgeEmbeddingStore
        knowledgeEmbeddingStore.addAll(embeddings, segments);

        log.info("event=EMBEDDINGS_STORED filename={} segmentCount={} embeddingsStored={}",
                filename, segments.size(), embeddings.size());

        // 7. Save/update KnowledgeDocument entity
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ValidationException("User not found"));

        KnowledgeDocument knowledgeDocument;
        if (existingDoc.isPresent()) {
            knowledgeDocument = existingDoc.get();
            knowledgeDocument.setSegmentCount(segments.size());
            knowledgeDocument.setUpdatedAt(Instant.now());
            knowledgeDocument.setFilePath(filePath);
            knowledgeDocument.setSourceType(sourceType);
        } else {
            knowledgeDocument = new KnowledgeDocument(user, filename, domain, category, sourceType);
            knowledgeDocument.setSegmentCount(segments.size());
            knowledgeDocument.setFilePath(filePath);
            if (optionalMetadata != null) {
                knowledgeDocument.setDocumentType(optionalMetadata.get("document_type"));
                knowledgeDocument.setLanguage(optionalMetadata.get("language"));
                knowledgeDocument.setProject(optionalMetadata.get("project"));
                knowledgeDocument.setVersion(optionalMetadata.get("version"));
            }
        }

        knowledgeDocument = knowledgeDocumentRepository.save(knowledgeDocument);

        // 8. Return KnowledgeIngestResponse
        return new KnowledgeIngestResponse(
                knowledgeDocument.getId(),
                segments.size(),
                domain,
                category,
                sourceType
        );
    }

    private String parseDocument(MultipartFile file) {
        try {
            DocumentParser parser = new ApacheTikaDocumentParser();
            InputStream inputStream = file.getInputStream();
            dev.langchain4j.data.document.Document parsedDoc = parser.parse(inputStream);
            String text = parsedDoc.text();

            if (text == null || text.isBlank()) {
                throw new UnprocessableFileException("File contained no extractable text");
            }

            return text;
        } catch (IOException e) {
            throw new UnprocessableFileException("File could not be parsed");
        } catch (UnprocessableFileException e) {
            throw e;
        } catch (Exception e) {
            throw new UnprocessableFileException("File could not be parsed");
        }
    }

    private Metadata buildSegmentMetadata(Map<String, String> metadataMap) {
        Metadata metadata = new Metadata();
        for (Map.Entry<String, String> entry : metadataMap.entrySet()) {
            metadata.put(entry.getKey(), entry.getValue());
        }
        return metadata;
    }

    private void removeOldEmbeddings(Long userId, String filename) {
        try {
            knowledgeEmbeddingStore.removeAll(
                    metadataKey("user_id").isEqualTo(String.valueOf(userId))
                            .and(metadataKey("source").isEqualTo(filename))
            );
            log.debug("Old embeddings removed for user={}, source={}", userId, filename);
        } catch (Exception e) {
            log.warn("Failed to remove old embeddings for user={}, source={}: {}", userId, filename, e.getMessage());
        }
    }
}
