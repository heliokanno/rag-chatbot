# Requirements: Backend Knowledge Platform

## Introduction

Evolução do backend para suportar a AI Development Knowledge Platform — organização de conhecimento por domínios/categorias, pipeline de ingestão com metadata rica, retrieval avançado com filtros, source attribution, anti-hallucination e endpoints especializados.

Pré-requisito: `backend/001-project-setup` concluído.

---

## Requirements

### Knowledge Domains and Categories

WHEN organizing knowledge in the system
THE SYSTEM SHALL support two initial domains: `PROJECT` and `DEVELOPMENT`

WHEN a document belongs to the PROJECT domain
THE SYSTEM SHALL allow categories: REQUIREMENTS, BUSINESS_RULES, USE_CASES, DOMAIN, FEATURES, WORKFLOWS, INTEGRATIONS, API, DATA_MODEL

WHEN a document belongs to the DEVELOPMENT domain
THE SYSTEM SHALL allow categories: ARCHITECTURE, SPECIFICATIONS, TECHNICAL_DECISIONS, SOURCE_CODE, DATABASE, MIGRATIONS, API, TESTS, INFRASTRUCTURE, CI_CD, DOCUMENTATION, GUIDELINES, CONFIGURATION

WHEN new domains or categories need to be added
THE SYSTEM SHALL support extensible enums without schema alteration

WHEN a document is ingested
THE SYSTEM SHALL require association with a domain and a category

### Knowledge Ingestion Pipeline

WHEN a user sends a POST request to `/api/knowledge/ingest`
THE SYSTEM SHALL accept file upload with required metadata: `domain`, `category`, `sourceType`

WHEN processing an ingested document
THE SYSTEM SHALL execute a decoupled pipeline: Loader → Parser → Metadata Extraction → Chunking → Embedding → Store

WHEN receiving a document for ingestion
THE SYSTEM SHALL support types: Markdown, TXT, PDF, DOCX (extensible)

WHEN chunking a document
THE SYSTEM SHALL use configurable parameters from `RagProperties` (already externalized in 001)

WHEN storing a chunk in the vector store
THE SYSTEM SHALL include minimum metadata: `domain`, `category`, `source`, `sourceType`, `fileName`, `filePath`, `user_id`, `createdAt`

WHEN a user ingests a document with the same `user_id` + `filename` + `domain` + `category`
THE SYSTEM SHALL deduplicate (replace existing)

WHEN ingestion completes successfully
THE SYSTEM SHALL return `documentId`, `segmentCount`, `domain`, `category`

WHEN optional metadata is provided (version, branch, commit, module, package, class, method, language, project)
THE SYSTEM SHALL include it in chunk metadata

WHEN a user uploads via `POST /api/documents/upload` (existing endpoint)
THE SYSTEM SHALL continue functioning as before (backward compatibility)

### Advanced Retrieval

WHEN performing vector search
THE SYSTEM SHALL support filtering by: `domain`, `category`, `sourceType`, `project`, `user_id`

WHEN a query specifies topK
THE SYSTEM SHALL override the default configuration value

WHEN a query specifies similarity threshold
THE SYSTEM SHALL override the default configuration value

WHEN no filters are specified in a query
THE SYSTEM SHALL search across all knowledge belonging to the user

WHEN designing the retrieval architecture
THE SYSTEM SHALL allow future addition of Hybrid Search

WHEN returning search results
THE SYSTEM SHALL include similarity score for each result

### Context Builder

WHEN formatting context for the LLM
THE SYSTEM SHALL include origin: `[DOMAIN / CATEGORY]\nSource: filename (similarity: X.XX)\n\n<content>`

WHEN ordering context segments
THE SYSTEM SHALL sort by relevance (highest similarity first)

WHEN building context
THE SYSTEM SHALL respect a maximum character limit

WHEN used by different endpoints
THE SYSTEM SHALL operate as a decoupled, reusable component

### Prompt Builder

WHEN generating a prompt
THE SYSTEM SHALL structure as: SYSTEM INSTRUCTIONS + CONTEXT + QUESTION

WHEN including system instructions
THE SYSTEM SHALL embed anti-hallucination guidelines

WHEN configuring the system prompt
THE SYSTEM SHALL support parametrization (not hardcoded)

WHEN generating prompts
THE SYSTEM SHALL remain generic (not coupled to language or domain)

### Source Attribution

WHEN returning a RAG response
THE SYSTEM SHALL include a `sources` field with the list of sources used

WHEN listing a source
THE SYSTEM SHALL include: `fileName`, `domain`, `category`, `similarity`

WHEN source details are available
THE SYSTEM SHALL optionally include: `filePath`, `sourceType`, `project`

WHEN no relevant documents are found
THE SYSTEM SHALL return `sources` as an empty list

WHEN classifying the response
THE SYSTEM SHALL include `confidenceLevel`: KNOWN, INFERENCE, SUGGESTION, or UNKNOWN

### Specialized Query Endpoints

WHEN a user sends a POST request to `/api/rag/query`
THE SYSTEM SHALL perform a generic query with optional filters

WHEN a user sends a POST request to `/api/project/query`
THE SYSTEM SHALL prioritize PROJECT domain, complementing with DEVELOPMENT

WHEN a user sends a POST request to `/api/developer/query`
THE SYSTEM SHALL prioritize DEVELOPMENT domain, complementing with PROJECT

WHEN receiving a query request
THE SYSTEM SHALL accept body: `{ question, domains?, categories?, topK? }`

WHEN returning a query response
THE SYSTEM SHALL return: `{ answer, confidenceLevel, sources }`

WHEN no filters are provided in the request
THE SYSTEM SHALL search across all user knowledge

### Observability

WHEN processing a RAG query
THE SYSTEM SHALL log events: QUERY_RECEIVED, EMBEDDING_CREATED, VECTOR_SEARCH_STARTED, DOCUMENTS_RETRIEVED, CONTEXT_BUILT, LLM_REQUEST_STARTED, LLM_RESPONSE_RECEIVED

WHEN logging metrics
THE SYSTEM SHALL record: domain, categories, topK, retrievedDocuments, similarityScores, retrievalLatency, llmLatency, totalLatency

WHEN logging
THE SYSTEM SHALL NOT include sensitive information

### Database

WHEN setting up the knowledge platform database
THE SYSTEM SHALL create migration `V7__create_knowledge_documents_table.sql`

WHEN storing knowledge embeddings
THE SYSTEM SHALL use a separate table `knowledge_embeddings` with dimension 768 (Ollama model)

WHEN updating the database
THE SYSTEM SHALL maintain the existing `embeddings` table for backward compatibility

### Security

WHEN a user accesses knowledge platform endpoints
THE SYSTEM SHALL require JWT authentication

WHEN a user queries knowledge
THE SYSTEM SHALL isolate data by `user_id`

WHEN sending context to the LLM
THE SYSTEM SHALL NOT include secrets
