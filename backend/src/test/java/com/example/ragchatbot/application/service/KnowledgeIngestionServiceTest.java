package com.example.ragchatbot.application.service;

import com.example.ragchatbot.application.dto.KnowledgeIngestResponse;
import com.example.ragchatbot.domain.entity.KnowledgeDocument;
import com.example.ragchatbot.domain.entity.User;
import com.example.ragchatbot.domain.exception.UnprocessableFileException;
import com.example.ragchatbot.domain.exception.ValidationException;
import com.example.ragchatbot.infrastructure.config.RagProperties;
import com.example.ragchatbot.infrastructure.persistence.KnowledgeDocumentRepository;
import com.example.ragchatbot.infrastructure.persistence.UserRepository;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.store.embedding.EmbeddingStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import dev.langchain4j.store.embedding.filter.Filter;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class KnowledgeIngestionServiceTest {

    @Mock
    private EmbeddingStore<TextSegment> knowledgeEmbeddingStore;

    @Mock
    private EmbeddingModel embeddingModel;

    @Mock
    private MetadataExtractor metadataExtractor;

    @Mock
    private DocumentChunker documentChunker;

    @Mock
    private KnowledgeDocumentRepository knowledgeDocumentRepository;

    @Mock
    private UserRepository userRepository;

    private KnowledgeIngestionService service;

    private static final Long USER_ID = 1L;
    private static final String DOMAIN = "DEVELOPMENT";
    private static final String CATEGORY = "ARCHITECTURE";
    private static final String SOURCE_TYPE = "MARKDOWN";

    @BeforeEach
    void setUp() {
        RagProperties ragProperties = new RagProperties(500, 50, 5, 0.6, "documents");
        service = new KnowledgeIngestionService(
                knowledgeEmbeddingStore,
                embeddingModel,
                metadataExtractor,
                documentChunker,
                knowledgeDocumentRepository,
                userRepository,
                ragProperties
        );
    }

    @Test
    @DisplayName("Ingestão com sucesso de novo documento retorna resposta com segmentCount correto")
    void ingest_newDocument_returnsResponseWithCorrectSegmentCount() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "architecture.md", "text/plain", "# Architecture\nThis is the architecture doc.".getBytes());

        Map<String, String> metadataMap = Map.of(
                "user_id", "1", "domain", DOMAIN, "category", CATEGORY,
                "source", "architecture.md", "source_type", SOURCE_TYPE,
                "file_name", "architecture.md", "file_path", "docs/architecture.md",
                "created_at", "2024-01-01T00:00:00Z"
        );

        TextSegment segment1 = TextSegment.from("# Architecture", new Metadata());
        TextSegment segment2 = TextSegment.from("This is the architecture doc.", new Metadata());
        List<TextSegment> segments = List.of(segment1, segment2);

        Embedding emb1 = Embedding.from(new float[]{0.1f, 0.2f});
        Embedding emb2 = Embedding.from(new float[]{0.3f, 0.4f});

        when(metadataExtractor.extract(eq(USER_ID), eq("architecture.md"), eq("docs/architecture.md"),
                eq(DOMAIN), eq(CATEGORY), eq(SOURCE_TYPE), any()))
                .thenReturn(metadataMap);
        when(documentChunker.chunk(anyString(), any(Metadata.class))).thenReturn(segments);
        when(knowledgeDocumentRepository.findByUserIdAndFilenameAndDomainAndCategory(USER_ID, "architecture.md", DOMAIN, CATEGORY))
                .thenReturn(Optional.empty());
        when(embeddingModel.embedAll(segments)).thenReturn(Response.from(List.of(emb1, emb2)));

        User user = new User();
        user.setId(USER_ID);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        KnowledgeDocument savedDoc = new KnowledgeDocument(user, "architecture.md", DOMAIN, CATEGORY, SOURCE_TYPE);
        savedDoc.setId(UUID.randomUUID());
        savedDoc.setSegmentCount(2);
        when(knowledgeDocumentRepository.save(any(KnowledgeDocument.class))).thenReturn(savedDoc);

        KnowledgeIngestResponse response = service.ingest(USER_ID, file, DOMAIN, CATEGORY, SOURCE_TYPE,
                "docs/architecture.md", null);

        assertNotNull(response);
        assertEquals(2, response.segmentCount());
        assertEquals(DOMAIN, response.domain());
        assertEquals(CATEGORY, response.category());
        assertEquals(SOURCE_TYPE, response.sourceType());

        verify(knowledgeEmbeddingStore).addAll(eq(List.of(emb1, emb2)), eq(segments));
        verify(knowledgeDocumentRepository).save(any(KnowledgeDocument.class));
    }

    @Test
    @DisplayName("Ingestão de documento existente remove embeddings antigos e atualiza entidade")
    void ingest_existingDocument_removesOldEmbeddingsAndUpdatesEntity() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "architecture.md", "text/plain", "# Updated Architecture".getBytes());

        Map<String, String> metadataMap = Map.of(
                "user_id", "1", "domain", DOMAIN, "category", CATEGORY,
                "source", "architecture.md", "source_type", SOURCE_TYPE,
                "file_name", "architecture.md", "file_path", "",
                "created_at", "2024-01-01T00:00:00Z"
        );

        TextSegment segment = TextSegment.from("# Updated Architecture", new Metadata());
        List<TextSegment> segments = List.of(segment);
        Embedding emb = Embedding.from(new float[]{0.5f, 0.6f});

        User user = new User();
        user.setId(USER_ID);

        KnowledgeDocument existingDoc = new KnowledgeDocument(user, "architecture.md", DOMAIN, CATEGORY, SOURCE_TYPE);
        existingDoc.setId(UUID.randomUUID());
        existingDoc.setSegmentCount(5);

        when(metadataExtractor.extract(eq(USER_ID), eq("architecture.md"), isNull(),
                eq(DOMAIN), eq(CATEGORY), eq(SOURCE_TYPE), any()))
                .thenReturn(metadataMap);
        when(documentChunker.chunk(anyString(), any(Metadata.class))).thenReturn(segments);
        when(knowledgeDocumentRepository.findByUserIdAndFilenameAndDomainAndCategory(USER_ID, "architecture.md", DOMAIN, CATEGORY))
                .thenReturn(Optional.of(existingDoc));
        when(embeddingModel.embedAll(segments)).thenReturn(Response.from(List.of(emb)));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(knowledgeDocumentRepository.save(any(KnowledgeDocument.class))).thenReturn(existingDoc);

        KnowledgeIngestResponse response = service.ingest(USER_ID, file, DOMAIN, CATEGORY, SOURCE_TYPE,
                null, null);

        assertNotNull(response);
        assertEquals(1, response.segmentCount());

        verify(knowledgeEmbeddingStore).removeAll(any(Filter.class));
        verify(knowledgeEmbeddingStore).addAll(eq(List.of(emb)), eq(segments));
    }

    @Test
    @DisplayName("Ingestão com filename nulo lança ValidationException")
    void ingest_nullFilename_throwsValidationException() {
        MockMultipartFile file = new MockMultipartFile(
                "file", null, "text/plain", "content".getBytes());

        assertThrows(ValidationException.class,
                () -> service.ingest(USER_ID, file, DOMAIN, CATEGORY, SOURCE_TYPE, null, null));
    }

    @Test
    @DisplayName("Ingestão com filename vazio lança ValidationException")
    void ingest_emptyFilename_throwsValidationException() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "  ", "text/plain", "content".getBytes());

        assertThrows(ValidationException.class,
                () -> service.ingest(USER_ID, file, DOMAIN, CATEGORY, SOURCE_TYPE, null, null));
    }

    @Test
    @DisplayName("Ingestão com usuário não encontrado lança ValidationException")
    void ingest_userNotFound_throwsValidationException() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.md", "text/plain", "Some content here.".getBytes());

        Map<String, String> metadataMap = Map.of("user_id", "1", "domain", DOMAIN, "category", CATEGORY,
                "source", "test.md", "source_type", SOURCE_TYPE,
                "file_name", "test.md", "file_path", "",
                "created_at", "2024-01-01T00:00:00Z");

        TextSegment segment = TextSegment.from("Some content here.", new Metadata());

        when(metadataExtractor.extract(anyLong(), anyString(), isNull(), anyString(), anyString(), anyString(), any()))
                .thenReturn(metadataMap);
        when(documentChunker.chunk(anyString(), any(Metadata.class))).thenReturn(List.of(segment));
        when(knowledgeDocumentRepository.findByUserIdAndFilenameAndDomainAndCategory(anyLong(), anyString(), anyString(), anyString()))
                .thenReturn(Optional.empty());
        when(embeddingModel.embedAll(anyList())).thenReturn(Response.from(List.of(Embedding.from(new float[]{0.1f}))));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThrows(ValidationException.class,
                () -> service.ingest(USER_ID, file, DOMAIN, CATEGORY, SOURCE_TYPE, null, null));
    }
}
