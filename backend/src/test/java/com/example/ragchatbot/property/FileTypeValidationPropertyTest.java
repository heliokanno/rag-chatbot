package com.example.ragchatbot.property;

import com.example.ragchatbot.infrastructure.config.RagProperties;
import com.example.ragchatbot.domain.exception.UnsupportedFileTypeException;
import com.example.ragchatbot.infrastructure.persistence.DocumentRepository;
import com.example.ragchatbot.infrastructure.persistence.UserRepository;
import com.example.ragchatbot.application.service.DocumentIngestionService;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import net.jqwik.api.*;
import org.mockito.Mockito;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Property 6: File type validation
 *
 * For any uploaded file, the ingestion service accepts the file if and only if its
 * extension is one of {pdf, docx, txt} AND its content-type matches the expected
 * MIME type for that extension. All other files are rejected with a 415 status
 * (UnsupportedFileTypeException).
 *
 * **Validates: Requirements 4.2, 4.10**
 */
@Tag("full-platform-upgrade")
class FileTypeValidationPropertyTest {

    private static final Map<String, String> VALID_COMBINATIONS = Map.of(
            "pdf", "application/pdf",
            "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "txt", "text/plain"
    );

    private final EmbeddingStore<TextSegment> embeddingStore = Mockito.mock(EmbeddingStore.class);
    private final EmbeddingModel embeddingModel = Mockito.mock(EmbeddingModel.class);
    private final DocumentRepository documentRepository = Mockito.mock(DocumentRepository.class);
    private final UserRepository userRepository = Mockito.mock(UserRepository.class);
    private final RagProperties ragProperties = new RagProperties(500, 50, 5, 0.6, "classpath:documents/");

    private final DocumentIngestionService service = new DocumentIngestionService(
            embeddingStore, embeddingModel, documentRepository, userRepository, ragProperties);

    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void validFileTypeCombinationsAreAccepted(
            @ForAll("validFileCombinations") FileTypeInput input) {
        MultipartFile mockFile = createMockFile(input.filename(), input.contentType(), 1024);

        // Valid combinations should NOT throw UnsupportedFileTypeException.
        // They may throw other exceptions (e.g., during parsing), which is fine —
        // the key property is that file type validation passes.
        try {
            service.ingestFile(1L, mockFile);
        } catch (UnsupportedFileTypeException e) {
            fail("Valid file type combination should not throw UnsupportedFileTypeException: "
                    + "extension=" + input.extension() + ", contentType=" + input.contentType());
        } catch (Exception e) {
            // Other exceptions (e.g., from parsing, repository) are expected and acceptable
            // since we're only testing file type validation
        }

        Mockito.reset(embeddingStore, embeddingModel, documentRepository, userRepository);
    }

    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void invalidFileTypeCombinationsAreRejected(
            @ForAll("invalidFileCombinations") FileTypeInput input) {
        MultipartFile mockFile = createMockFile(input.filename(), input.contentType(), 1024);

        assertThrows(UnsupportedFileTypeException.class,
                () -> service.ingestFile(1L, mockFile),
                "Invalid file type combination should throw UnsupportedFileTypeException: "
                        + "extension=" + input.extension() + ", contentType=" + input.contentType());

        Mockito.reset(embeddingStore, embeddingModel, documentRepository, userRepository);
    }

    // --- Generators ---

    @Provide
    Arbitrary<FileTypeInput> validFileCombinations() {
        return Arbitraries.of(VALID_COMBINATIONS.entrySet().stream().toList())
                .flatMap(entry -> Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(20)
                        .map(baseName -> new FileTypeInput(
                                baseName + "." + entry.getKey(),
                                entry.getKey(),
                                entry.getValue())));
    }

    @Provide
    Arbitrary<FileTypeInput> invalidFileCombinations() {
        // Case 1: Unsupported extension with arbitrary content-type
        Arbitrary<FileTypeInput> unsupportedExtension = Arbitraries.strings()
                .alpha()
                .ofMinLength(1)
                .ofMaxLength(5)
                .filter(ext -> !VALID_COMBINATIONS.containsKey(ext.toLowerCase()))
                .flatMap(ext -> Arbitraries.of(
                        "application/pdf",
                        "text/plain",
                        "application/octet-stream",
                        "image/png",
                        "application/json"
                ).map(ct -> new FileTypeInput("document." + ext, ext, ct)));

        // Case 2: Valid extension but mismatched content-type
        Arbitrary<FileTypeInput> mismatchedContentType = Arbitraries.of(
                VALID_COMBINATIONS.entrySet().stream().toList()
        ).flatMap(entry -> {
            String extension = entry.getKey();
            String correctMime = entry.getValue();
            // Pick a content-type that does NOT match the expected one
            return Arbitraries.of(
                    "application/octet-stream",
                    "image/png",
                    "application/json",
                    "text/html",
                    "application/xml"
            ).filter(ct -> !ct.equalsIgnoreCase(correctMime))
                    .map(ct -> new FileTypeInput("document." + extension, extension, ct));
        });

        // Case 3: No extension at all
        Arbitrary<FileTypeInput> noExtension = Arbitraries.strings()
                .alpha()
                .ofMinLength(1)
                .ofMaxLength(20)
                .map(name -> new FileTypeInput(name, "", "application/pdf"));

        return Arbitraries.oneOf(unsupportedExtension, mismatchedContentType, noExtension);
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

    record FileTypeInput(String filename, String extension, String contentType) {}
}
