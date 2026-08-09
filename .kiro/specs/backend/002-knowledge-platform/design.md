# Design: Backend Knowledge Platform

## Overview

Adiciona ao backend a camada de Knowledge (domínios, categorias, ingestão, retrieval, context, prompt, query) sem alterar funcionalidades existentes.

Pré-requisito: `backend/001-project-setup` concluído (Ollama configurado, RAG externalizado, CORS ativo).

## Novos Pacotes

```
backend/src/main/java/com/example/ragchatbot/
├── knowledge/
│   ├── domain/
│   │   ├── KnowledgeDomain.java           # Enum: PROJECT, DEVELOPMENT
│   │   ├── KnowledgeCategory.java         # Enum extensível
│   │   └── KnowledgeSourceType.java       # Enum: MARKDOWN, PDF, etc.
│   ├── ingest/
│   │   ├── IngestionPipeline.java         # Orquestra fluxo completo
│   │   ├── DocumentChunker.java           # Chunking configurável
│   │   └── MetadataExtractor.java         # Constrói metadata JSON
│   ├── retrieval/
│   │   ├── KnowledgeRetriever.java        # Busca vetorial com filtros
│   │   └── ContextBuilder.java            # Formata contexto com sources
│   └── prompt/
│       ├── PromptBuilder.java             # Monta prompt estruturado
│       └── ConfidenceLevel.java           # Enum: KNOWN, INFERENCE, SUGGESTION, UNKNOWN
```

## Novos Controllers

```java
// POST /api/knowledge/ingest
KnowledgeIngestController

// POST /api/rag/query
RagQueryController

// POST /api/project/query
ProjectQueryController

// POST /api/developer/query
DeveloperQueryController
```

## Novos DTOs

```java
record KnowledgeIngestResponse(UUID documentId, int segmentCount, String domain, String category, String sourceType)
record KnowledgeQueryRequest(String question, List<String> domains, List<String> categories, Integer topK)
record KnowledgeQueryResponse(String answer, String confidenceLevel, List<SourceInfo> sources)
record SourceInfo(String fileName, String domain, String category, String sourceType, String filePath, double similarity)
```

## Nova Entity

```java
@Entity @Table(name = "knowledge_documents")
public class KnowledgeDocument {
    UUID id, Long userId, String filename, String filePath,
    String domain, String category, String sourceType,
    String language, String project, String version,
    int segmentCount, String status, Instant createdAt, Instant updatedAt
}
```

## Nova Migration (V6)

```sql
CREATE TABLE knowledge_documents (...);
-- knowledge_embeddings criada pelo PgVectorEmbeddingStore com createTable=true
```

## KnowledgeQueryService (Orquestração)

```
Request → KnowledgeRetriever.retrieve(userId, query, filter)
       → ContextBuilder.buildContext(segments)
       → PromptBuilder.buildSystemPrompt(context)
       → ChatLanguageModel.generate(prompt + question)
       → Parse confidence + Extract sources
       → KnowledgeQueryResponse
```

## EmbeddingStore Separado

```java
@Bean("knowledgeEmbeddingStore")
public EmbeddingStore<TextSegment> knowledgeEmbeddingStore(DataSource ds) {
    return PgVectorEmbeddingStore.datasourceBuilder()
            .datasource(ds)
            .table("knowledge_embeddings")
            .dimension(768)  // nomic-embed-text
            .createTable(true)
            .build();
}
```

Bean existente (`embeddingStore`, tabela `embeddings`) mantido para `/api/documents/upload` e `/api/chat`.

## Anti-Hallucination (System Prompt)

```
You are an AI assistant for software development.
Answer questions using ONLY the provided context when available.

CONFIDENCE GUIDELINES:
- KNOWN: Information found directly in the provided context.
- INFERENCE: Conclusion derived from the context.
- SUGGESTION: Proposal beyond what the context contains.
- UNKNOWN: No relevant information found.

Always start your response with [KNOWN], [INFERENCE], [SUGGESTION], or [UNKNOWN].
Always cite sources when using context information.
Never invent information not present in the context.
If documents contain conflicting information, highlight the conflict.
```
