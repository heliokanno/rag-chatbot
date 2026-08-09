# Requirements: Backend Project Setup

## Introduction

Esta spec cobre a reestruturação do backend para funcionar dentro do monorepo (diretório `backend/`), a externalização de configurações (Ollama, RAG, datasource), remoção do frontend estático, configuração de CORS, e preparação para a Knowledge Platform.

---

## Requirements

### Requirement 1: Reestruturação para Monorepo

1. Todo o código Spring Boot (pom.xml, mvnw, src/, .mvn/) DEVE residir em `backend/`.
2. O comando `cd backend && ./mvnw compile` DEVE funcionar sem erros.
3. Os testes existentes DEVEM continuar passando após a movimentação.

### Requirement 2: Remoção do Frontend Estático

1. O diretório `src/main/resources/static/` DEVE ser removido do backend.
2. O `SecurityConfig` DEVE remover permissões para recursos estáticos (`/`, `/index.html`, `/chat.html`, `/css/**`, `/js/**`).
3. O backend DEVE ser uma API REST pura (não serve HTML).

### Requirement 3: Configuração CORS

1. O backend DEVE configurar CORS para permitir requests do frontend React.
2. As origens permitidas DEVEM ser configuráveis via variável de ambiente `CORS_ALLOWED_ORIGINS`.
3. Default: `http://localhost:5173,http://localhost:3000`.
4. CORS DEVE permitir: GET, POST, PUT, DELETE, OPTIONS.
5. CORS DEVE permitir headers: Authorization, Content-Type.

### Requirement 4: Externalização do Ollama

1. A URL do Ollama DEVE ser configurável: `OLLAMA_BASE_URL` (default: `http://localhost:11434`).
2. O modelo de chat DEVE ser configurável: `OLLAMA_CHAT_MODEL` (default: `qwen3`).
3. O modelo de embedding DEVE ser configurável: `OLLAMA_EMBEDDING_MODEL` (default: `nomic-embed-text`).
4. O EmbeddingModel DEVE usar Ollama em vez de AllMiniLmL6V2 local.
5. A dimensão do vetor DEVE ser ajustada para o modelo configurado (768 para nomic-embed-text).

### Requirement 5: Externalização do RAG

1. Chunk size DEVE ser configurável: `RAG_CHUNK_SIZE` (default: 500).
2. Chunk overlap DEVE ser configurável: `RAG_CHUNK_OVERLAP` (default: 50).
3. Top-K DEVE ser configurável: `RAG_TOP_K` (default: 5).
4. Similarity threshold DEVE ser configurável: `RAG_SIMILARITY_THRESHOLD` (default: 0.6).
5. O `DocumentIngestionService` e `UserScopedContentRetrieverFactory` DEVEM usar essas propriedades em vez de constantes hardcoded.

### Requirement 6: Externalização do Datasource

1. Host, porta, nome, usuário e senha do banco DEVEM ser configuráveis via variáveis de ambiente: `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`.
2. Defaults: localhost, 5432, ragchatbot, raguser, ragpass.

### Requirement 7: Backward Compatibility

1. Todos os endpoints existentes DEVEM continuar funcionando: `/api/auth/*`, `/api/chat`, `/api/conversations/*`, `/api/documents/upload`.
2. Todos os testes existentes DEVEM passar.
3. O schema do banco (V1–V5) NÃO DEVE ser alterado.
