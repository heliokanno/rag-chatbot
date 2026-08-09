# Requirements: Backend Knowledge Platform

## Introduction

Evolução do backend para suportar a AI Development Knowledge Platform — organização de conhecimento por domínios/categorias, pipeline de ingestão com metadata rica, retrieval avançado com filtros, source attribution, anti-hallucination e endpoints especializados.

Pré-requisito: `backend/001-project-setup` concluído.

---

## Requirements

### Requirement 1: Knowledge Domains and Categories

1. O sistema DEVE suportar dois domínios iniciais: `PROJECT` e `DEVELOPMENT`.
2. O domínio `PROJECT` DEVE possuir categorias: REQUIREMENTS, BUSINESS_RULES, USE_CASES, DOMAIN, FEATURES, WORKFLOWS, INTEGRATIONS, API, DATA_MODEL.
3. O domínio `DEVELOPMENT` DEVE possuir categorias: ARCHITECTURE, SPECIFICATIONS, TECHNICAL_DECISIONS, SOURCE_CODE, DATABASE, MIGRATIONS, API, TESTS, INFRASTRUCTURE, CI_CD, DOCUMENTATION, GUIDELINES, CONFIGURATION.
4. A arquitetura DEVE permitir adicionar novos domínios/categorias sem alteração de schema (enums extensíveis).
5. Todo documento ingerido DEVE ser associado a um domínio e uma categoria.

### Requirement 2: Knowledge Ingestion Pipeline

1. `POST /api/knowledge/ingest` DEVE aceitar upload com metadata: `domain`, `category`, `sourceType` (obrigatórios).
2. Pipeline desacoplado: Loader → Parser → Metadata Extraction → Chunking → Embedding → Store.
3. Tipos suportados: Markdown, TXT, PDF, DOCX (extensível).
4. Chunking configurável via `RagProperties` (já externalizado na 001).
5. Cada chunk DEVE ter metadata mínima: `domain`, `category`, `source`, `sourceType`, `fileName`, `filePath`, `user_id`, `createdAt`.
6. Deduplicação por `user_id` + `filename` + `domain` + `category`.
7. Retornar: `documentId`, `segmentCount`, `domain`, `category`.
8. Metadata opcional aceita: `version`, `branch`, `commit`, `module`, `package`, `class`, `method`, `language`, `project`.
9. `POST /api/documents/upload` existente DEVE continuar funcionando (backward compat).

### Requirement 3: Advanced Retrieval

1. Busca vetorial com filtering por: `domain`, `category`, `sourceType`, `project`, `user_id`.
2. `top-k` configurável (default da config, override por request).
3. `similarity-threshold` configurável (default da config, override por request).
4. Filtros opcionais — sem filtros busca em todo o conhecimento do usuário.
5. Arquitetura que permita Hybrid Search futuro.
6. Resultados incluem score de similaridade.

### Requirement 4: Context Builder

1. Formatar cada trecho com origem: `[DOMAIN / CATEGORY]\nSource: filename (similarity: X.XX)\n\n<content>`.
2. Ordenar por relevância (maior similaridade primeiro).
3. Respeitar limite máximo de caracteres para o contexto.
4. Componente desacoplado — reutilizável por diferentes endpoints.

### Requirement 5: Prompt Builder

1. Gerar prompt: SYSTEM INSTRUCTIONS + CONTEXT + QUESTION.
2. Incluir guidelines de anti-hallucination no system prompt.
3. System prompt configurável/parametrizado (não hardcoded).
4. Genérico (não acoplado a idioma ou domínio).

### Requirement 6: Source Attribution

1. Respostas RAG DEVEM incluir campo `sources` com lista de fontes.
2. Cada fonte: `fileName`, `domain`, `category`, `similarity`.
3. Opcional: `filePath`, `sourceType`, `project`.
4. Sem documentos relevantes → `sources` = lista vazia.
5. Incluir `confidenceLevel`: KNOWN, INFERENCE, SUGGESTION, UNKNOWN.

### Requirement 7: Specialized Query Endpoints

1. `POST /api/rag/query` — query genérica com filtros opcionais.
2. `POST /api/project/query` — prioriza PROJECT, complementa com DEVELOPMENT.
3. `POST /api/developer/query` — prioriza DEVELOPMENT, complementa com PROJECT.
4. Request: `{ question, domains?, categories?, topK? }`.
5. Response: `{ answer, confidenceLevel, sources }`.
6. Sem filtros → busca em todo o conhecimento do usuário.

### Requirement 8: Observability

1. Logar eventos: QUERY_RECEIVED, EMBEDDING_CREATED, VECTOR_SEARCH_STARTED, DOCUMENTS_RETRIEVED, CONTEXT_BUILT, LLM_REQUEST_STARTED, LLM_RESPONSE_RECEIVED.
2. Métricas: domain, categories, topK, retrievedDocuments, similarityScores, retrievalLatency, llmLatency, totalLatency.
3. Não logar informações sensíveis.

### Requirement 9: Database

1. Criar migration `V6__create_knowledge_documents_table.sql`.
2. Criar tabela `knowledge_embeddings` com dimensão do modelo Ollama (768).
3. Manter tabela `embeddings` antiga para backward compat.

### Requirement 10: Security

1. Novos endpoints DEVEM requerer autenticação JWT.
2. Dados de conhecimento isolados por `user_id`.
3. Secrets NÃO enviados ao LLM.
