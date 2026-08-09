# Tasks: Backend Knowledge Platform

Pré-requisito: `backend/001-project-setup` concluído.

## Tasks

- [ ] 1. Knowledge Domain Model
  - [ ] 1.1 Criar `knowledge/domain/KnowledgeDomain.java`
  - [ ] 1.2 Criar `knowledge/domain/KnowledgeCategory.java`
  - [ ] 1.3 Criar `knowledge/domain/KnowledgeSourceType.java`
  - [ ] 1.4 Criar `knowledge/prompt/ConfidenceLevel.java`
  - _Requirements: 1.1, 1.2, 1.3, 1.4_

- [ ] 2. Entity e Migration
  - [ ] 2.1 Criar `entity/KnowledgeDocument.java`
  - [ ] 2.2 Criar `repository/KnowledgeDocumentRepository.java`
  - [ ] 2.3 Criar migration `V6__create_knowledge_documents_table.sql`
  - [ ] 2.4 Configurar bean `knowledgeEmbeddingStore` (tabela `knowledge_embeddings`, 768 dims)
  - _Requirements: 1.5, 2.6, 9.1, 9.2, 9.3_

- [ ] 3. DTOs
  - [ ] 3.1 Criar `KnowledgeIngestResponse.java`
  - [ ] 3.2 Criar `KnowledgeQueryRequest.java`
  - [ ] 3.3 Criar `KnowledgeQueryResponse.java`
  - [ ] 3.4 Criar `SourceInfo.java`
  - _Requirements: 6.1, 6.2, 6.3, 7.4, 7.5_

- [ ] 4. Ingestion Pipeline
  - [ ] 4.1 Criar `knowledge/ingest/MetadataExtractor.java`
  - [ ] 4.2 Criar `knowledge/ingest/DocumentChunker.java`
  - [ ] 4.3 Criar `knowledge/ingest/IngestionPipeline.java`
  - [ ] 4.4 Criar `controller/KnowledgeIngestController.java` (POST /api/knowledge/ingest)
  - _Requirements: 2.1, 2.2, 2.3, 2.4, 2.5, 2.6, 2.7, 2.8, 2.9_

- [ ] 5. Retrieval e Context
  - [ ] 5.1 Criar `knowledge/retrieval/KnowledgeRetriever.java`
  - [ ] 5.2 Criar `knowledge/retrieval/ContextBuilder.java`
  - [ ] 5.3 Criar `knowledge/prompt/PromptBuilder.java`
  - _Requirements: 3.1, 3.2, 3.3, 3.4, 3.5, 3.6, 4.1, 4.2, 4.3, 4.4, 5.1, 5.2, 5.3, 5.4_

- [ ] 6. Query Service e Endpoints
  - [ ] 6.1 Criar `service/KnowledgeQueryService.java`
  - [ ] 6.2 Criar `controller/RagQueryController.java` (POST /api/rag/query)
  - [ ] 6.3 Criar `controller/ProjectQueryController.java` (POST /api/project/query)
  - [ ] 6.4 Criar `controller/DeveloperQueryController.java` (POST /api/developer/query)
  - _Requirements: 7.1, 7.2, 7.3, 7.4, 7.5, 7.6_

- [ ] 7. Observabilidade
  - [ ] 7.1 Adicionar logging estruturado no pipeline (KnowledgeQueryService, KnowledgeRetriever, IngestionPipeline)
  - _Requirements: 8.1, 8.2, 8.3_

- [ ] 8. Security
  - [ ] 8.1 Atualizar SecurityConfig para proteger novos endpoints
  - _Requirements: 10.1, 10.2, 10.3_

- [ ] 9. Testes
  - [ ] 9.1 Testes unitários: IngestionPipeline, DocumentChunker, MetadataExtractor
  - [ ] 9.2 Testes unitários: KnowledgeRetriever, ContextBuilder, PromptBuilder
  - [ ] 9.3 Testes de controller: KnowledgeIngestController, RagQueryController
  - [ ] 9.4 Teste de integração: fluxo completo ingest → query com Testcontainers
  - _Requirements: todos_
