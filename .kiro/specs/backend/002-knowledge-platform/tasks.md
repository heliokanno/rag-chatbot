# Implementation Plan: Backend Knowledge Platform

Pré-requisito: `backend/001-project-setup` concluído.

## Overview

Implementação da Knowledge Platform no backend seguindo Clean Architecture. Componentes distribuídos nas camadas existentes (`domain/`, `application/dto/`, `application/service/`, `entrypoint/rest/`, `infrastructure/`). Arquivos criados anteriormente no pacote `knowledge/` precisam ser movidos para `domain/`.

## Tasks

- [x] 1. Domain Model e Infraestrutura Base (DONE)
  - [x] 1.1 Criar `domain/entity/KnowledgeDocument.java` — entidade JPA com metadata rica
    - _Requirements: Knowledge Domains and Categories, Database_
  - [x] 1.2 Criar `infrastructure/persistence/KnowledgeDocumentRepository.java` — repositório JPA com método de deduplicação
    - _Requirements: Knowledge Ingestion Pipeline (deduplicação), Database_
  - [x] 1.3 Criar migration `V7__create_knowledge_documents_table.sql` — tabela com índices para domain, category, user_id
    - _Requirements: Database_
  - [x] 1.4 Adicionar bean `knowledgeEmbeddingStore` em `RagConfiguration.java` — tabela `knowledge_embeddings`, 768 dims, createTable=true
    - _Requirements: Database_

- [x] 2. Refatorar Domain Value Objects (mover de `knowledge/` para `domain/`)
  - [x] 2.1 Mover `knowledge/domain/KnowledgeDomain.java` → `domain/KnowledgeDomain.java`
    - Alterar package para `com.example.ragchatbot.domain`
    - Enum extensível: PROJECT, DEVELOPMENT
    - _Requirements: Knowledge Domains and Categories_
  - [x] 2.2 Mover `knowledge/domain/KnowledgeCategory.java` → `domain/KnowledgeCategory.java`
    - Alterar package para `com.example.ragchatbot.domain`
    - Enum extensível com categorias de PROJECT e DEVELOPMENT
    - _Requirements: Knowledge Domains and Categories_
  - [x] 2.3 Mover `knowledge/domain/KnowledgeSourceType.java` → `domain/KnowledgeSourceType.java`
    - Alterar package para `com.example.ragchatbot.domain`
    - Enum: MARKDOWN, TXT, PDF, DOCX (extensível)
    - _Requirements: Knowledge Ingestion Pipeline_
  - [x] 2.4 Mover `knowledge/prompt/ConfidenceLevel.java` → `domain/ConfidenceLevel.java`
    - Alterar package para `com.example.ragchatbot.domain`
    - Enum: KNOWN, INFERENCE, SUGGESTION, UNKNOWN
    - _Requirements: Source Attribution_
  - [x] 2.5 Atualizar imports em `KnowledgeDocument.java` e `KnowledgeDocumentRepository.java` para usar novo package `domain` e remover diretório `knowledge/` (antigo pacote top-level) após mover todos os arquivos
    - _Requirements: Knowledge Domains and Categories_

- [x] 3. DTOs da Knowledge Platform
  - [x] 3.1 Criar `application/dto/KnowledgeIngestResponse.java`
    - Record com: documentId (UUID), segmentCount (int), domain (String), category (String), sourceType (String)
    - _Requirements: Knowledge Ingestion Pipeline_
  - [x] 3.2 Criar `application/dto/KnowledgeQueryRequest.java`
    - Record com: question (String), domains (List<String>), categories (List<String>), topK (Integer)
    - _Requirements: Specialized Query Endpoints_
  - [x] 3.3 Criar `application/dto/KnowledgeQueryResponse.java`
    - Record com: answer (String), confidenceLevel (String), sources (List<SourceInfo>)
    - _Requirements: Specialized Query Endpoints, Source Attribution_
  - [x] 3.4 Criar `application/dto/SourceInfo.java`
    - Record com: fileName, domain, category, sourceType, filePath, similarity (double)
    - _Requirements: Source Attribution_

- [x] 4. Ingestion Pipeline Services
  - [x] 4.1 Criar `application/service/MetadataExtractor.java`
    - Constrói metadata JSON a partir do request (domain, category, sourceType, fileName, filePath, user_id, createdAt + opcionais)
    - _Requirements: Knowledge Ingestion Pipeline_
  - [x] 4.2 Criar `application/service/DocumentChunker.java`
    - Chunking configurável via RagProperties (chunk-size, chunk-overlap)
    - Usa DocumentSplitter do LangChain4j
    - _Requirements: Knowledge Ingestion Pipeline_
  - [x] 4.3 Criar `application/service/KnowledgeIngestionService.java`
    - Orquestra pipeline completo: parse → metadata extraction → chunking → embedding → store
    - Deduplicação por user_id + filename + domain + category (deleta segmentos anteriores)
    - Persiste KnowledgeDocument com segmentCount e status
    - Retorna KnowledgeIngestResponse
    - _Requirements: Knowledge Ingestion Pipeline_

- [x] 5. Checkpoint - Verificar ingestion pipeline
  - Ensure all tests pass, ask the user if questions arise.

- [x] 6. Retrieval, Context e Prompt Services
  - [x] 6.1 Criar `application/service/KnowledgeRetriever.java`
    - Busca vetorial no knowledgeEmbeddingStore com filtros por domain, category, sourceType, project, user_id
    - Suporte a topK e similarityThreshold configuráveis (override do default)
    - Inclui similarity score em cada resultado
    - _Requirements: Advanced Retrieval_
  - [x] 6.2 Criar `application/service/ContextBuilder.java`
    - Formata segmentos como: `[DOMAIN / CATEGORY]\nSource: filename (similarity: X.XX)\n\n<content>`
    - Ordena por relevância (highest similarity first)
    - Respeita limite máximo de caracteres
    - Componente desacoplado e reutilizável
    - _Requirements: Context Builder_
  - [x] 6.3 Criar `application/service/PromptBuilder.java`
    - Estrutura: SYSTEM INSTRUCTIONS + CONTEXT + QUESTION
    - System prompt com anti-hallucination guidelines (parametrizável, não hardcoded)
    - Genérico (não acoplado a linguagem ou domínio)
    - _Requirements: Prompt Builder_

- [x] 7. Query Service e Controllers
  - [x] 7.1 Criar `application/service/KnowledgeQueryService.java`
    - Orquestra: KnowledgeRetriever → ContextBuilder → PromptBuilder → ChatLanguageModel → parse confidence → extract sources
    - Retorna KnowledgeQueryResponse com answer, confidenceLevel, sources
    - _Requirements: Specialized Query Endpoints, Source Attribution_
  - [x] 7.2 Criar `entrypoint/rest/KnowledgeIngestController.java`
    - POST /api/knowledge/ingest — aceita multipart (file + metadata: domain, category, sourceType)
    - Retorna KnowledgeIngestResponse
    - _Requirements: Knowledge Ingestion Pipeline_
  - [x] 7.3 Criar `entrypoint/rest/RagQueryController.java`
    - POST /api/rag/query — query genérica com filtros opcionais
    - _Requirements: Specialized Query Endpoints_
  - [x] 7.4 Criar `entrypoint/rest/ProjectQueryController.java`
    - POST /api/project/query — prioriza PROJECT domain, complementa com DEVELOPMENT
    - _Requirements: Specialized Query Endpoints_
  - [x] 7.5 Criar `entrypoint/rest/DeveloperQueryController.java`
    - POST /api/developer/query — prioriza DEVELOPMENT domain, complementa com PROJECT
    - _Requirements: Specialized Query Endpoints_

- [x] 8. Checkpoint - Verificar query pipeline end-to-end
  - Ensure all tests pass, ask the user if questions arise.

- [x] 9. Observabilidade
  - [x] 9.1 Adicionar logging estruturado em KnowledgeIngestionService
    - Eventos: INGEST_RECEIVED, DOCUMENT_PARSED, CHUNKS_CREATED, EMBEDDINGS_STORED
    - Métricas: segmentCount, chunking latency
    - _Requirements: Observability_
  - [x] 9.2 Adicionar logging estruturado em KnowledgeQueryService e KnowledgeRetriever
    - Eventos: QUERY_RECEIVED, EMBEDDING_CREATED, VECTOR_SEARCH_STARTED, DOCUMENTS_RETRIEVED, CONTEXT_BUILT, LLM_REQUEST_STARTED, LLM_RESPONSE_RECEIVED
    - Métricas: domain, categories, topK, retrievedDocuments, similarityScores, retrievalLatency, llmLatency, totalLatency
    - Não incluir informações sensíveis
    - _Requirements: Observability_

- [x] 10. Security
  - [x] 10.1 Atualizar `infrastructure/security/SecurityConfig.java`
    - Proteger novos endpoints com JWT: /api/knowledge/**, /api/rag/**, /api/project/**, /api/developer/**
    - Garantir isolamento de dados por user_id em todas as queries
    - _Requirements: Security_

- [x] 11. Checkpoint - Build completo e revisão de segurança
  - Ensure all tests pass, ask the user if questions arise.

- [x] 12. Testes do Knowledge Pipeline
  - [x]* 12.1 Testes unitários: MetadataExtractor, DocumentChunker
    - Testar construção de metadata com todos os campos obrigatórios e opcionais
    - Testar chunking com diferentes tamanhos e overlap
    - Arquivo: `src/test/java/com/example/ragchatbot/knowledge/MetadataExtractorTest.java`
    - Arquivo: `src/test/java/com/example/ragchatbot/knowledge/DocumentChunkerTest.java`
    - _Requirements: Knowledge Ingestion Pipeline_
  - [x]* 12.2 Testes unitários: KnowledgeIngestionService
    - Testar fluxo completo de ingestão com mocks (EmbeddingModel, EmbeddingStore, KnowledgeDocumentRepository)
    - Testar deduplicação (substitui documento existente)
    - Arquivo: `src/test/java/com/example/ragchatbot/knowledge/KnowledgeIngestionServiceTest.java`
    - _Requirements: Knowledge Ingestion Pipeline_
  - [x]* 12.3 Testes unitários: KnowledgeRetriever, ContextBuilder, PromptBuilder
    - Testar filtros de busca (domain, category, user_id)
    - Testar formatação de contexto com source attribution
    - Testar estrutura do prompt (system + context + question)
    - Arquivo: `src/test/java/com/example/ragchatbot/knowledge/KnowledgeRetrieverTest.java`
    - Arquivo: `src/test/java/com/example/ragchatbot/knowledge/ContextBuilderTest.java`
    - Arquivo: `src/test/java/com/example/ragchatbot/knowledge/PromptBuilderTest.java`
    - _Requirements: Advanced Retrieval, Context Builder, Prompt Builder_
  - [x]* 12.4 Testes unitários: KnowledgeQueryService
    - Testar orquestração completa com mocks
    - Testar parse de confidence level da resposta do LLM
    - Testar extração de sources
    - Arquivo: `src/test/java/com/example/ragchatbot/knowledge/KnowledgeQueryServiceTest.java`
    - _Requirements: Specialized Query Endpoints, Source Attribution_
  - [x]* 12.5 Testes de controller: KnowledgeIngestController, RagQueryController
    - MockMvc com @WebMvcTest
    - Testar status codes, validações, cenários autenticados e não-autenticados
    - Arquivo: `src/test/java/com/example/ragchatbot/controller/KnowledgeIngestControllerTest.java`
    - Arquivo: `src/test/java/com/example/ragchatbot/controller/RagQueryControllerTest.java`
    - _Requirements: Knowledge Ingestion Pipeline, Specialized Query Endpoints, Security_
  - [x]* 12.6 Teste de integração: fluxo ingest → query com Testcontainers
    - @SpringBootTest com PostgreSQL real (pgvector/pgvector:pg16)
    - Mock de ChatLanguageModel e EmbeddingModel
    - Testar ingestão de documento, busca vetorial e resposta com sources
    - Arquivo: `src/test/java/com/example/ragchatbot/integration/KnowledgePipelineIntegrationTest.java`
    - _Requirements: Knowledge Ingestion Pipeline, Advanced Retrieval, Source Attribution_

- [x] 13. Final Checkpoint - Todos os testes passam
  - Ensure all tests pass, ask the user if questions arise.

## Notes

- Tasks marcadas com `*` são opcionais e podem ser ignoradas para um MVP mais rápido
- Cada task referencia requirements específicos para rastreabilidade
- Checkpoints garantem validação incremental
- O base path para todos os arquivos Java é: `backend/src/main/java/com/example/ragchatbot/`
- Testes ficam em: `backend/src/test/java/com/example/ragchatbot/`
- Group 1 já está completo (entity, repository, migration, embedding store bean)
- Group 2 é prioridade — mover arquivos do pacote `knowledge/` para `domain/` antes de prosseguir

## Task Dependency Graph

```json
{
  "waves": [
    { "id": 0, "tasks": ["2.1", "2.2", "2.3", "2.4"] },
    { "id": 1, "tasks": ["2.5", "3.1", "3.2", "3.3", "3.4"] },
    { "id": 2, "tasks": ["4.1", "4.2"] },
    { "id": 3, "tasks": ["4.3", "6.1"] },
    { "id": 4, "tasks": ["6.2", "6.3"] },
    { "id": 5, "tasks": ["7.1"] },
    { "id": 6, "tasks": ["7.2", "7.3", "7.4", "7.5"] },
    { "id": 7, "tasks": ["9.1", "9.2", "10.1"] },
    { "id": 8, "tasks": ["12.1", "12.2", "12.3"] },
    { "id": 9, "tasks": ["12.4", "12.5"] },
    { "id": 10, "tasks": ["12.6"] }
  ]
}
```
