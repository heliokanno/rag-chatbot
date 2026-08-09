package com.example.ragchatbot.application.service;

import com.example.ragchatbot.application.dto.UploadResponse;
import com.example.ragchatbot.domain.entity.Document;
import com.example.ragchatbot.domain.entity.User;
import com.example.ragchatbot.domain.exception.ConflictException;
import com.example.ragchatbot.domain.exception.FileTooLargeException;
import com.example.ragchatbot.domain.exception.UnprocessableFileException;
import com.example.ragchatbot.domain.exception.UnsupportedFileTypeException;
import com.example.ragchatbot.domain.exception.ValidationException;
import com.example.ragchatbot.infrastructure.config.RagProperties;
import com.example.ragchatbot.infrastructure.persistence.DocumentRepository;
import com.example.ragchatbot.infrastructure.persistence.UserRepository;
import dev.langchain4j.data.document.DocumentParser;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.document.parser.apache.tika.ApacheTikaDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

@Service
public class DocumentIngestionService {

    private static final Logger log = LoggerFactory.getLogger(DocumentIngestionService.class);

    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024; // 10 MB
    private static final int MAX_FILENAME_LENGTH = 255;

    private static final Map<String, String> SUPPORTED_TYPES = Map.of(
            "pdf", "application/pdf",
            "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "txt", "text/plain"
    );

    private final EmbeddingStore<TextSegment> embeddingStore;
    private final EmbeddingModel embeddingModel;
    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final RagProperties ragProperties;

    public DocumentIngestionService(EmbeddingStore<TextSegment> embeddingStore,
                                    EmbeddingModel embeddingModel,
                                    DocumentRepository documentRepository,
                                    UserRepository userRepository,
                                    RagProperties ragProperties) {
        this.embeddingStore = embeddingStore;
        this.embeddingModel = embeddingModel;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.ragProperties = ragProperties;
    }

    /**
     * Ingest a multipart file uploaded by a user.
     * Validates the file, parses it, splits into segments, embeds, and stores.
     */
    public UploadResponse ingestFile(Long userId, MultipartFile file) {
        if (file.isEmpty() || file.getSize() == 0) {
            throw new ValidationException("File must not be empty");
        }

        String filename = file.getOriginalFilename();
        if (filename == null || filename.isBlank()) {
            throw new ValidationException("File must not be empty");
        }

        if (filename.length() > MAX_FILENAME_LENGTH) {
            throw new ValidationException("Filename exceeds 255 characters");
        }

        String extension = getFileExtension(filename).toLowerCase();
        String contentType = file.getContentType();

        if (!SUPPORTED_TYPES.containsKey(extension)) {
            throw new UnsupportedFileTypeException("Unsupported file type. Supported: PDF, DOCX, TXT");
        }

        String expectedContentType = SUPPORTED_TYPES.get(extension);
        if (contentType == null || !contentType.equalsIgnoreCase(expectedContentType)) {
            throw new UnsupportedFileTypeException("Unsupported file type. Supported: PDF, DOCX, TXT");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new FileTooLargeException("File exceeds maximum size of 10 MB");
        }

        if (documentRepository.existsByUserIdAndFilename(userId, filename)) {
            throw new ConflictException("Document with filename '" + filename + "' already exists");
        }

        String extractedText;
        try {
            DocumentParser parser = new ApacheTikaDocumentParser();
            InputStream inputStream = file.getInputStream();
            dev.langchain4j.data.document.Document parsedDoc = parser.parse(inputStream);
            extractedText = parsedDoc.text();
        } catch (IOException e) {
            throw new UnprocessableFileException("File could not be parsed");
        } catch (Exception e) {
            throw new UnprocessableFileException("File could not be parsed");
        }

        if (extractedText == null || extractedText.isBlank()) {
            throw new UnprocessableFileException("File contained no extractable text");
        }

        dev.langchain4j.data.document.Document langchainDoc = dev.langchain4j.data.document.Document.from(
                extractedText,
                Metadata.from("user_id", userId.toString()).put("source", filename)
        );

        List<TextSegment> segments = DocumentSplitters.recursive(ragProperties.chunkSize(), ragProperties.chunkOverlap())
                .split(langchainDoc);

        List<Embedding> embeddings = embeddingModel.embedAll(segments).content();

        for (TextSegment segment : segments) {
            segment.metadata().put("user_id", userId.toString());
            segment.metadata().put("source", filename);
        }
        embeddingStore.addAll(embeddings, segments);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ValidationException("User not found"));

        Document document = new Document(user, filename, segments.size());
        document = documentRepository.save(document);

        log.info("Document '{}' ingested for user {}. Segments: {}", filename, userId, segments.size());

        return new UploadResponse(document.getId(), segments.size());
    }

    @PostConstruct
    public void ingestDocumentsOnStartup() {
        log.info("Starting document ingestion from path: {}", ragProperties.documentsPath());

        EmbeddingStoreIngestor ingestor = EmbeddingStoreIngestor.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(embeddingModel)
                .documentSplitter(DocumentSplitters.recursive(ragProperties.chunkSize(), ragProperties.chunkOverlap()))
                .build();

        DocumentParser parser = new ApacheTikaDocumentParser();
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();

        try {
            Resource[] resources = resolver.getResources(ragProperties.documentsPath() + "**/*");
            int count = 0;

            for (Resource resource : resources) {
                if (resource.isReadable() && resource.getFilename() != null) {
                    if (documentRepository.existsByUserIdAndFilename(null, resource.getFilename())) {
                        log.info("Document already ingested, skipping: {}", resource.getFilename());
                        continue;
                    }

                    try {
                        dev.langchain4j.data.document.Document document = dev.langchain4j.data.document.Document.from(
                                new String(resource.getInputStream().readAllBytes()),
                                Metadata.from("source", resource.getFilename())
                        );
                        ingestor.ingest(document);
                        count++;
                        log.info("Document ingested: {}", resource.getFilename());
                    } catch (Exception e) {
                        log.warn("Failed to process document: {} - {}", resource.getFilename(), e.getMessage());
                    }
                }
            }

            log.info("Ingestion complete. {} document(s) processed.", count);
        } catch (IOException e) {
            log.error("Error fetching documents from path: {}", ragProperties.documentsPath(), e);
        }
    }

    private String getFileExtension(String filename) {
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex < 0 || lastDotIndex == filename.length() - 1) {
            return "";
        }
        return filename.substring(lastDotIndex + 1);
    }
}
