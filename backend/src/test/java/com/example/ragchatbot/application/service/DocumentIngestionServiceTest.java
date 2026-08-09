package com.example.ragchatbot.application.service;

import com.example.ragchatbot.infrastructure.config.RagProperties;
import com.example.ragchatbot.application.dto.UploadResponse;
import com.example.ragchatbot.domain.entity.Document;
import com.example.ragchatbot.domain.entity.User;
import com.example.ragchatbot.domain.exception.ConflictException;
import com.example.ragchatbot.domain.exception.FileTooLargeException;
import com.example.ragchatbot.domain.exception.UnprocessableFileException;
import com.example.ragchatbot.domain.exception.UnsupportedFileTypeException;
import com.example.ragchatbot.domain.exception.ValidationException;
import com.example.ragchatbot.infrastructure.persistence.DocumentRepository;
import com.example.ragchatbot.infrastructure.persistence.UserRepository;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.store.embedding.EmbeddingStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentIngestionServiceTest {

    @Mock
    private EmbeddingStore<TextSegment> embeddingStore;

    @Mock
    private EmbeddingModel embeddingModel;

    @Mock
    private DocumentRepository documentRepository;

    @Mock
    private UserRepository userRepository;

    private DocumentIngestionService service;

    private static final Long USER_ID = 1L;

    @BeforeEach
    void setUp() {
        RagProperties ragProperties = new RagProperties(500, 50, 5, 0.6, "classpath:documents/");
        service = new DocumentIngestionService(embeddingStore, embeddingModel, documentRepository, userRepository, ragProperties);
    }

    @Test
    void ingestFile_emptyFile_throwsValidationException() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.txt", "text/plain", new byte[0]);

        ValidationException ex = assertThrows(ValidationException.class,
                () -> service.ingestFile(USER_ID, file));
        assertEquals("File must not be empty", ex.getMessage());
    }

    @Test
    void ingestFile_filenameTooLong_throwsValidationException() {
        String longName = "a".repeat(252) + ".txt"; // 256 chars total
        MockMultipartFile file = new MockMultipartFile(
                "file", longName, "text/plain", "content".getBytes());

        ValidationException ex = assertThrows(ValidationException.class,
                () -> service.ingestFile(USER_ID, file));
        assertEquals("Filename exceeds 255 characters", ex.getMessage());
    }

    @Test
    void ingestFile_unsupportedExtension_throwsUnsupportedFileTypeException() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.csv", "text/csv", "data".getBytes());

        UnsupportedFileTypeException ex = assertThrows(UnsupportedFileTypeException.class,
                () -> service.ingestFile(USER_ID, file));
        assertEquals("Unsupported file type. Supported: PDF, DOCX, TXT", ex.getMessage());
    }

    @Test
    void ingestFile_mismatchedContentType_throwsUnsupportedFileTypeException() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.txt", "application/pdf", "content".getBytes());

        UnsupportedFileTypeException ex = assertThrows(UnsupportedFileTypeException.class,
                () -> service.ingestFile(USER_ID, file));
        assertEquals("Unsupported file type. Supported: PDF, DOCX, TXT", ex.getMessage());
    }

    @Test
    void ingestFile_fileTooLarge_throwsFileTooLargeException() {
        byte[] largeContent = new byte[10 * 1024 * 1024 + 1]; // > 10 MB
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.txt", "text/plain", largeContent);

        FileTooLargeException ex = assertThrows(FileTooLargeException.class,
                () -> service.ingestFile(USER_ID, file));
        assertEquals("File exceeds maximum size of 10 MB", ex.getMessage());
    }

    @Test
    void ingestFile_duplicateDocument_throwsConflictException() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.txt", "text/plain", "content".getBytes());

        when(documentRepository.existsByUserIdAndFilename(USER_ID, "test.txt")).thenReturn(true);

        ConflictException ex = assertThrows(ConflictException.class,
                () -> service.ingestFile(USER_ID, file));
        assertTrue(ex.getMessage().contains("already exists"));
    }

    @Test
    void ingestFile_noExtractableText_throwsUnprocessableFileException() {
        // A file with only whitespace content - Tika may throw or return blank
        MockMultipartFile file = new MockMultipartFile(
                "file", "empty.txt", "text/plain", "   ".getBytes());

        when(documentRepository.existsByUserIdAndFilename(USER_ID, "empty.txt")).thenReturn(false);

        // Either "File contained no extractable text" or "File could not be parsed" is acceptable
        UnprocessableFileException ex = assertThrows(UnprocessableFileException.class,
                () -> service.ingestFile(USER_ID, file));
        assertTrue(
                ex.getMessage().equals("File contained no extractable text")
                        || ex.getMessage().equals("File could not be parsed"),
                "Expected unprocessable file message but got: " + ex.getMessage());
    }

    @Test
    void ingestFile_validTextFile_returnsUploadResponse() {
        String content = "This is valid document content that will be ingested and embedded.";
        MockMultipartFile file = new MockMultipartFile(
                "file", "doc.txt", "text/plain", content.getBytes());

        when(documentRepository.existsByUserIdAndFilename(USER_ID, "doc.txt")).thenReturn(false);

        // Mock embedding model response
        Embedding mockEmbedding = Embedding.from(new float[384]);
        Response<List<Embedding>> embeddingResponse = Response.from(List.of(mockEmbedding));
        when(embeddingModel.embedAll(anyList())).thenReturn(embeddingResponse);

        // Mock user lookup
        User user = new User("testuser", "hashedpassword");
        user.setId(USER_ID);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        // Mock document save
        Document savedDoc = new Document(user, "doc.txt", 1);
        UUID docId = UUID.randomUUID();
        savedDoc.setId(docId);
        when(documentRepository.save(any(Document.class))).thenReturn(savedDoc);

        UploadResponse response = service.ingestFile(USER_ID, file);

        assertNotNull(response);
        assertEquals(docId, response.documentId());
        assertTrue(response.segmentCount() > 0);

        // Verify embedding store was called
        verify(embeddingStore).addAll(anyList(), anyList());
    }

    @Test
    void ingestFile_filenameExactly255Chars_passes() {
        String name = "a".repeat(251) + ".txt"; // exactly 255 chars
        String content = "Valid content for testing.";
        MockMultipartFile file = new MockMultipartFile(
                "file", name, "text/plain", content.getBytes());

        when(documentRepository.existsByUserIdAndFilename(USER_ID, name)).thenReturn(false);

        Embedding mockEmbedding = Embedding.from(new float[384]);
        Response<List<Embedding>> embeddingResponse = Response.from(List.of(mockEmbedding));
        when(embeddingModel.embedAll(anyList())).thenReturn(embeddingResponse);

        User user = new User("testuser", "hashedpassword");
        user.setId(USER_ID);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        Document savedDoc = new Document(user, name, 1);
        savedDoc.setId(UUID.randomUUID());
        when(documentRepository.save(any(Document.class))).thenReturn(savedDoc);

        // Should not throw
        UploadResponse response = service.ingestFile(USER_ID, file);
        assertNotNull(response);
    }

    @Test
    void ingestFile_validFile_storesUserIdInMetadata() {
        String content = "Document content for metadata verification.";
        MockMultipartFile file = new MockMultipartFile(
                "file", "meta.txt", "text/plain", content.getBytes());

        when(documentRepository.existsByUserIdAndFilename(USER_ID, "meta.txt")).thenReturn(false);

        Embedding mockEmbedding = Embedding.from(new float[384]);
        Response<List<Embedding>> embeddingResponse = Response.from(List.of(mockEmbedding));
        when(embeddingModel.embedAll(anyList())).thenReturn(embeddingResponse);

        User user = new User("testuser", "hashedpassword");
        user.setId(USER_ID);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        Document savedDoc = new Document(user, "meta.txt", 1);
        savedDoc.setId(UUID.randomUUID());
        when(documentRepository.save(any(Document.class))).thenReturn(savedDoc);

        service.ingestFile(USER_ID, file);

        // Capture the segments stored in embedding store
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<TextSegment>> segmentsCaptor = ArgumentCaptor.forClass(List.class);
        verify(embeddingStore).addAll(anyList(), segmentsCaptor.capture());

        List<TextSegment> storedSegments = segmentsCaptor.getValue();
        assertFalse(storedSegments.isEmpty());
        for (TextSegment segment : storedSegments) {
            assertEquals(USER_ID.toString(), segment.metadata().getString("user_id"));
            assertEquals("meta.txt", segment.metadata().getString("source"));
        }
    }
}
