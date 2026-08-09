# Requirements: Backend Project Setup

## Introduction

Reestruturação do backend para funcionar dentro do monorepo (diretório `backend/`), externalização de configurações (Ollama, RAG, datasource), remoção do frontend estático, configuração de CORS, e preparação para a Knowledge Platform.

---

## Requirements

### Reestruturação para Monorepo

WHEN the backend code is organized in the monorepo
THE SYSTEM SHALL place all Spring Boot files (pom.xml, mvnw, mvnw.cmd, .mvn/, src/) inside `backend/`

WHEN a developer runs `cd backend && ./mvnw compile`
THE SYSTEM SHALL compile without errors

WHEN the backend is moved to the `backend/` directory
THE SYSTEM SHALL ensure all existing tests continue passing

### Remoção do Frontend Estático

WHEN the backend is configured as a pure REST API
THE SYSTEM SHALL remove the `src/main/resources/static/` directory

WHEN the SecurityConfig is updated after static removal
THE SYSTEM SHALL remove permissions for static resources (`/`, `/index.html`, `/chat.html`, `/css/**`, `/js/**`)

WHEN a client requests HTML or static assets from the backend
THE SYSTEM SHALL NOT serve any HTML content (pure REST API)

### Configuração CORS

WHEN the frontend React app makes requests to the backend
THE SYSTEM SHALL allow cross-origin requests via CORS configuration

WHEN configuring allowed origins
THE SYSTEM SHALL read from environment variable `CORS_ALLOWED_ORIGINS` with default `http://localhost:5173,http://localhost:3000`

WHEN processing CORS requests
THE SYSTEM SHALL allow methods GET, POST, PUT, DELETE, OPTIONS

WHEN processing CORS requests
THE SYSTEM SHALL allow headers Authorization and Content-Type

### Externalização do Ollama

WHEN configuring the Ollama connection
THE SYSTEM SHALL read the base URL from `OLLAMA_BASE_URL` with default `http://localhost:11434`

WHEN configuring the chat model
THE SYSTEM SHALL read from `OLLAMA_CHAT_MODEL` with default `qwen3`

WHEN configuring the embedding model
THE SYSTEM SHALL read from `OLLAMA_EMBEDDING_MODEL` with default `nomic-embed-text`

WHEN creating the EmbeddingModel bean
THE SYSTEM SHALL use Ollama instead of AllMiniLmL6V2 local model

WHEN using nomic-embed-text as embedding model
THE SYSTEM SHALL set vector dimension to 768

### Externalização do RAG

WHEN configuring chunk size
THE SYSTEM SHALL read from `RAG_CHUNK_SIZE` with default 500

WHEN configuring chunk overlap
THE SYSTEM SHALL read from `RAG_CHUNK_OVERLAP` with default 50

WHEN configuring top-k results
THE SYSTEM SHALL read from `RAG_TOP_K` with default 5

WHEN configuring similarity threshold
THE SYSTEM SHALL read from `RAG_SIMILARITY_THRESHOLD` with default 0.6

WHEN DocumentIngestionService and UserScopedContentRetrieverFactory process documents
THE SYSTEM SHALL use externalized properties instead of hardcoded constants

### Externalização do Datasource

WHEN configuring the database connection
THE SYSTEM SHALL read host, port, name, user and password from `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`

WHEN no environment variables are set
THE SYSTEM SHALL use defaults: localhost, 5432, ragchatbot, raguser, ragpass

### Backward Compatibility

WHEN the restructuring is complete
THE SYSTEM SHALL ensure all existing endpoints continue working (`/api/auth/*`, `/api/chat`, `/api/conversations/*`, `/api/documents/upload`)

WHEN running the test suite after restructuring
THE SYSTEM SHALL pass all existing tests

WHEN validating the database schema
THE SYSTEM SHALL NOT alter migrations V1–V5
