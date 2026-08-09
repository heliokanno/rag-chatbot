package com.example.ragchatbot.property;

import com.example.ragchatbot.infrastructure.config.RagProperties;
import com.example.ragchatbot.domain.exception.ConflictException;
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
 * Property 8: Document ingestion deduplication
 *
 * For any source filename already present in the vector store for a given user,
 * re-ingesting that same filename SHALL not create additional embedding segments;
 * the segment count for that user remains unchanged.
 *
 * **Validates: Requirements 3.3, 3.8**
 */
@Tag("full-platform-upgrade")
class DocumentDeduplicationPropertyTest {

    private final EmbeddingStore<TextSegment> embeddingStore = Mockito.mock(EmbeddingStore.class);
    private final EmbeddingModel embeddingModel = Mockito.mock(EmbeddingModel.class);
    private final DocumentRepository documentRepository = Mockito.mock(DocumentRepository.class);
    private final UserRepository userRepository = Mockito.mock(UserRepository.class);
    private final RagProperties ragProperties = new RagProperties(500, 50, 5, 0.6, "classpath:documents/");

    private final DocumentIngestionService service = new DocumentIngestionService(
            embeddingStore, embeddingModel, documentRepository, userRepository, ragProperties);

    /**
     * For any arbitrary filename that already exists for a user,
     * attempting to ingest it again throws a ConflictException,
     * ensuring no additional embeddings are stored.
     */
    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void duplicateFilenameThrowsConflictException(
            @ForAll("validFilenames") String filename,
            @ForAll("userIds") Long userId) {

        // Simulate that the document already exists for this user
        when(documentRepository.existsByUserIdAndFilename(userId, filename)).thenReturn(true);

        // Create a mock multipart file with valid extension and content-type
        MultipartFile mockFile = createMockFile(filename, "text/plain", 1024);

        // Attempting to ingest a duplicate file must throw ConflictException
        ConflictException exception = assertThrows(ConflictException.class,
                () -> service.ingestFile(userId, mockFile),
                "Re-ingesting an existing filename should throw ConflictException: filename=" + filename);

        assertTrue(exception.getMessage().contains(filename),
                "Exception message should reference the duplicate filename");

        // Verify that no embeddings were added to the store
        verify(embeddingStore, never()).addAll(anyList(), anyList());

        Mockito.reset(embeddingStore, embeddingModel, documentRepository, userRepository);
    }

    // --- Generators ---

    @Provide
    Arbitrary<String> validFilenames() {
        // Generate filenames with .txt extension (valid type) and varying base names
        return Arbitraries.strings()
                .alpha()
                .ofMinLength(1)
                .ofMaxLength(50)
                .map(baseName -> baseName + ".txt");
    }

    @Provide
    Arbitrary<Long> userIds() {
        return Arbitraries.longs().between(1L, 1000L);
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
}
