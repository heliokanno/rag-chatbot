# Design: Backend Knowledge Platform

## Overview

Adiciona ao backend a camada de Knowledge (domínios, categorias, ingestão, retrieval, context, prompt, query) sem alterar funcionalidades existentes.

Pré-requisito: `backend/001-project-setup` concluído (Ollama configurado, RAG externalizado, CORS ativo).

## Novos Pacotes

Segue a Clean Architecture do projeto (package by layer). Componentes distribuídos nas camadas existentes:

```
backend/src/main/java/com/example/ragchatbot/
├── domain/
│   ├── entity/
│   │   └── KnowledgeDocument.java          # (já existe)
│   ├── exception/                           # (existente)
│   ├── KnowledgeDomain.java                # Enum: PROJECT, DEVELOPMENT
│   ├── KnowledgeCategory.java              # Enum extensível
│   ├── KnowledgeSourceType.java            # Enum: MARKDOWN, PDF, etc.
│   └── ConfidenceLevel.java                # Enum: KNOWN, INFERENCE, SUGGESTION, UNKNOWN
├── application/
│   ├── dto/                                 # (existente + novos DTOs)
│   │   ├── KnowledgeIngestResponse.java
│   │   ├── KnowledgeQueryRequest.java
│   │   ├── KnowledgeQueryResponse.java
│   │   └── SourceInfo.java
│   └── service/                             # (existente + novos services)
│       ├── KnowledgeIngestionService.java   # Orquestra fluxo completo de ingestão
│       ├── KnowledgeQueryService.java       # Orquestra query pipeline
│       ├── DocumentChunker.java             # Chunking configurável
│       ├── MetadataExtractor.java           # Constrói metadata JSON
│       ├── KnowledgeRetriever.java          # Busca vetorial com filtros
│       ├── ContextBuilder.java              # Formata contexto com sources
│       └── PromptBuilder.java               # Monta prompt estruturado
├── infrastructure/
│   ├── config/
│   │   └── RagConfiguration.java           # (já possui bean knowledgeEmbeddingStore)
│   └── persistence/
│       └── KnowledgeDocumentRepository.java # (já existe)
└── entrypoint/
    └── rest/
        ├── KnowledgeIngestController.java   # POST /api/knowledge/ingest
        ├── RagQueryController.java          # POST /api/rag/query
        ├── ProjectQueryController.java      # POST /api/project/query
        └── DeveloperQueryController.java    # POST /api/developer/query
```

Decisões:
1. **Enums em `domain/`** — são value objects do domínio, sem dependência externa. Ficam diretamente no pacote domain, mesmo nível que entity/ e exception/.
2. **Services em `application/service/`** — orquestração e lógica de aplicação na camada correta.
3. **Controllers em `entrypoint/rest/`** — porta de entrada REST, padrão do projeto.
4. **Infra em `infrastructure/`** — beans de config e repositórios JPA permanecem.

## Novos Controllers

```java
// POST /api/knowledge/ingest — entrypoint/rest/
KnowledgeIngestController

// POST /api/rag/query — entrypoint/rest/
RagQueryController

// POST /api/project/query — entrypoint/rest/
ProjectQueryController

// POST /api/developer/query — entrypoint/rest/
DeveloperQueryController
```

## Novos DTOs (application/dto/)

```java
record KnowledgeIngestResponse(UUID documentId, int segmentCount, String domain, String category, String sourceType)
record KnowledgeQueryRequest(String question, List<String> domains, List<String> categories, Integer topK)
record KnowledgeQueryResponse(String answer, String confidenceLevel, List<SourceInfo> sources)
record SourceInfo(String fileName, String domain, String category, String sourceType, String filePath, double similarity)
```

## Nova Entity (domain/entity/)

```java
@Entity @Table(name = "knowledge_documents")
public class KnowledgeDocument {
    UUID id, Long userId, String filename, String filePath,
    String domain, String category, String sourceType,
    String language, String project, String version,
    int segmentCount, String status, Instant createdAt, Instant updatedAt
}
```

## Nova Migration (V7)

```sql
-- V7__create_knowledge_documents_table.sql
CREATE TABLE knowledge_documents (...);
-- knowledge_embeddings criada pelo PgVectorEmbeddingStore com createTable=true
```

## KnowledgeQueryService (application/service/ — Orquestração)

```
Request → KnowledgeRetriever.retrieve(userId, query, filter)
       → ContextBuilder.buildContext(segments)
       → PromptBuilder.buildSystemPrompt(context)
       → ChatLanguageModel.generate(prompt + question)
       → Parse confidence + Extract sources
       → KnowledgeQueryResponse
```

## EmbeddingStore Separado (infrastructure/config/)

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
