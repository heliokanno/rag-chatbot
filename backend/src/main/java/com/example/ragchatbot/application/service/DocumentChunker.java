package com.example.ragchatbot.application.service;

import com.example.ragchatbot.infrastructure.config.RagProperties;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Divide o texto de um documento em chunks (TextSegments) usando parâmetros
 * configuráveis de chunk-size e chunk-overlap a partir de RagProperties.
 */
@Service
public class DocumentChunker {

    private static final Logger log = LoggerFactory.getLogger(DocumentChunker.class);

    private final RagProperties ragProperties;

    public DocumentChunker(RagProperties ragProperties) {
        this.ragProperties = ragProperties;
    }

    /**
     * Divide o texto em segmentos usando o splitter recursivo do LangChain4j.
     *
     * @param text     conteúdo completo do documento
     * @param metadata metadata base a ser anexada a cada segmento
     * @return lista de TextSegments com a metadata propagada
     */
    public List<TextSegment> chunk(String text, Metadata metadata) {
        int chunkSize = ragProperties.chunkSize();
        int chunkOverlap = ragProperties.chunkOverlap();

        log.debug("Chunking documento: chunkSize={}, chunkOverlap={}, textLength={}",
                chunkSize, chunkOverlap, text.length());

        DocumentSplitter splitter = DocumentSplitters.recursive(chunkSize, chunkOverlap);
        Document document = Document.from(text, metadata);
        List<TextSegment> segments = splitter.split(document);

        log.debug("Documento dividido em {} segmentos", segments.size());

        return segments;
    }
}
