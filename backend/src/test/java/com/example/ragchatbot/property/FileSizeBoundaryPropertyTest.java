package com.example.ragchatbot.property;

import com.example.ragchatbot.infrastructure.config.RagProperties;
import com.example.ragchatbot.domain.exception.FileTooLargeException;
import com.example.ragchatbot.domain.exception.ValidationException;
import com.example.ragchatbot.infrastructure.persistence.DocumentRepository;
import com.example.ragchatbot.infrastructure.persistence.UserRepository;
import com.example.ragchatbot.application.service.DocumentIngestionService;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import net.jqwik.api.*;
import org.mockito.Mockito;
import org.springframework.web.multipart.MultipartFile;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Property 7: File size boundary
 *
 * For any uploaded file with size > 10 MB, the ingestion service SHALL reject it
 * with 413 status (FileTooLargeException). For any file with size <= 10 MB and > 0 bytes,
 * the size check passes.
 *
 * **Validates: Requirements 4.3, 4.12**
 */
@Tag("full-platform-upgrade")
class FileSizeBoundaryPropertyTest {

    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024; // 10 MB

    private final EmbeddingStore<TextSegment> embeddingStore = Mockito.mock(EmbeddingStore.class);
    private final EmbeddingModel embeddingModel = Mockito.mock(EmbeddingModel.class);
    private final DocumentRepository documentRepository = Mockito.mock(DocumentRepository.class);
    private final UserRepository userRepository = Mockito.mock(UserRepository.class);
    private final RagProperties ragProperties = new RagProperties(500, 50, 5, 0.6, "classpath:documents/");

    private final DocumentIngestionService service = new DocumentIngestionService(
            embeddingStore, embeddingModel, documentRepository, userRepository, ragProperties);

    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void filesExceeding10MBAreRejected(@ForAll("sizesAboveLimit") long fileSize) {
        MultipartFile mockFile = createMockFile("document.pdf", "application/pdf", fileSize);

        assertThrows(FileTooLargeException.class,
                () -> service.ingestFile(1L, mockFile),
                "File with size " + fileSize + " bytes (> 10MB) should throw FileTooLargeException");

        Mockito.reset(embeddingStore, embeddingModel, documentRepository, userRepository);
    }

    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void filesWithin10MBPassSizeCheck(@ForAll("sizesWithinLimit") long fileSize) {
        MultipartFile mockFile = createMockFile("document.pdf", "application/pdf", fileSize);

        // Files within the size limit should NOT throw FileTooLargeException.
        // They may throw other exceptions (e.g., during parsing), which is fine —
        // the key property is that file size validation passes.
        try {
            service.ingestFile(1L, mockFile);
        } catch (FileTooLargeException e) {
            fail("File with size " + fileSize + " bytes (<= 10MB) should not throw FileTooLargeException");
        } catch (Exception e) {
            // Other exceptions (e.g., from parsing, repository) are expected and acceptable
            // since we're only testing file size validation
        }

        Mockito.reset(embeddingStore, embeddingModel, documentRepository, userRepository);
    }

    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void emptyFilesAreRejectedWithValidationException(@ForAll("zeroSizes") long fileSize) {
        MultipartFile mockFile = createEmptyMockFile("document.pdf", "application/pdf");

        assertThrows(ValidationException.class,
                () -> service.ingestFile(1L, mockFile),
                "Empty file (0 bytes) should throw ValidationException");

        Mockito.reset(embeddingStore, embeddingModel, documentRepository, userRepository);
    }

    // --- Generators ---

    @Provide
    Arbitrary<Long> sizesAboveLimit() {
        // Generate sizes just above the 10MB boundary and well above
        return Arbitraries.oneOf(
                // Just above boundary: 10MB + 1 to 10MB + 1KB
                Arbitraries.longs().between(MAX_FILE_SIZE + 1, MAX_FILE_SIZE + 1024),
                // Well above boundary: 10MB + 1KB to 50MB
                Arbitraries.longs().between(MAX_FILE_SIZE + 1024, 50L * 1024 * 1024)
        );
    }

    @Provide
    Arbitrary<Long> sizesWithinLimit() {
        // Generate sizes from 1 byte up to exactly 10MB
        return Arbitraries.oneOf(
                // Small files: 1 byte to 1KB
                Arbitraries.longs().between(1L, 1024L),
                // Medium files: 1KB to 5MB
                Arbitraries.longs().between(1024L, 5L * 1024 * 1024),
                // Near boundary: 9MB to exactly 10MB
                Arbitraries.longs().between(9L * 1024 * 1024, MAX_FILE_SIZE)
        );
    }

    @Provide
    Arbitrary<Long> zeroSizes() {
        // Always 0 — represents empty files
        return Arbitraries.just(0L);
    }

    // --- Helper methods ---

    private MultipartFile createMockFile(String filename, String contentType, long size) {
        MultipartFile file = Mockito.mock(MultipartFile.class);
        when(file.getOriginalFilename()).thenReturn(filename);
        when(file.getContentType()).thenReturn(contentType);
        when(file.getSize()).thenReturn(size);
        when(file.isEmpty()).thenReturn(false);
        return file;
    }

    private MultipartFile createEmptyMockFile(String filename, String contentType) {
        MultipartFile file = Mockito.mock(MultipartFile.class);
        when(file.getOriginalFilename()).thenReturn(filename);
        when(file.getContentType()).thenReturn(contentType);
        when(file.getSize()).thenReturn(0L);
        when(file.isEmpty()).thenReturn(true);
        return file;
    }
}
