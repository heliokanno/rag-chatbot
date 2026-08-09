# Arquitetura do Projeto

## Visão Geral

**AI Development Knowledge Platform** — plataforma genérica de conhecimento e assistência para desenvolvimento de software. Utiliza RAG para armazenar, consultar e utilizar conhecimento relacionado a projetos de software, sem acoplamento a linguagem, framework ou domínio específico.

## Estrutura do Monorepo

```
rag-chatbot/
├── backend/        # Spring Boot API REST (Java 21, Maven)
├── frontend/       # React SPA (TypeScript, Vite)
├── docs/           # Documentação técnica e funcional
├── docker/         # docker-compose.yml e configs de infraestrutura
├── .kiro/          # Configuração Kiro
└── README.md
```

## Stack Tecnológico

| Camada | Tecnologia | Custo |
|--------|-----------|-------|
| Backend | Spring Boot 3.3.x, Java 21 | Gratuito |
| Frontend | React 18+, TypeScript, Vite | Gratuito |
| RAG Framework | LangChain4j 0.36.x | Gratuito |
| LLM | Ollama (Qwen3 default, configurável) | Gratuito |
| Embeddings | Ollama (nomic-embed-text, configurável) | Gratuito |
| Vector Store | PostgreSQL 16 + pgvector | Gratuito |
| Banco Relacional | PostgreSQL 16 | Gratuito |
| Migrações | Flyway | Gratuito |
| Autenticação | JWT stateless (JJWT) | Gratuito |
| Parser de Documentos | Apache Tika | Gratuito |
| Infra local | Docker Compose | Gratuito |

## Diagrama de Arquitetura

```
                         Developer
                            │
                            ▼
                     React Frontend
                     (porta 5173 dev)
                            │
                            ▼ HTTP/REST
                     Spring Boot API
                     (porta 8080)
                            │
                 ┌──────────┴──────────┐
                 │                     │
                 ▼                     ▼
         Knowledge Services      Platform Services
         (RAG Pipeline)          (Auth, Conversations)
                 │
                 ▼
             LangChain4j
                 │
          ┌──────┴──────┐
          │             │
          ▼             ▼
      PostgreSQL       Ollama
      + pgvector     (porta 11434)
          │              │
          ▼              ▼
      Vector Search   Local LLM + Embeddings
```

## Conceito Principal: Knowledge Domains

O sistema separa conhecimento em domínios:

```
PROJECT KNOWLEDGE          DEVELOPMENT KNOWLEDGE
├── Requirements           ├── Architecture
├── Business Rules         ├── Specifications
├── Use Cases              ├── Technical Decisions
├── Domain                 ├── Source Code
├── Features               ├── Database
├── Workflows              ├── Migrations
├── Integrations           ├── API
├── API                    ├── Tests
└── Data Model             ├── Infrastructure
                           ├── CI/CD
                           ├── Documentation
                           ├── Guidelines
                           └── Configuration
```

Extensível para futuros domínios: ORGANIZATION, TEAM, PRODUCT, TECHNOLOGY, PROCESS.

## Componentes do Backend

### Knowledge Layer (novo)

- `KnowledgeDomain` — enum extensível (PROJECT, DEVELOPMENT)
- `KnowledgeCategory` — enum extensível (ARCHITECTURE, BUSINESS_RULES, etc.)
- `KnowledgeSource` — enum (MARKDOWN, PDF, SOURCE_CODE, etc.)
- `IngestionPipeline` — orquestra: Loader → Parser → Metadata → Chunking → Embedding → Store
- `ContextBuilder` — constrói contexto com source attribution para o LLM
- `PromptBuilder` — monta prompt estruturado (system + context + question)
- `KnowledgeRetriever` — busca vetorial com filtering por domain/category/metadata

### Platform Layer (existente, adaptado)

- `AuthController` / `AuthService` — registro e login JWT
- `ConversationController` / `ConversationService` — CRUD de conversas
- `ChatController` / `ChatbotService` — chat com RAG
- `PostgresChatMemoryStore` — memória de conversas persistida

### API Endpoints

```
# Autenticação
POST /api/auth/register
POST /api/auth/login

# Knowledge Platform (novos)
POST /api/knowledge/ingest       # Ingestão de documentos com metadata
POST /api/rag/query              # Query genérica com filtros
POST /api/project/query          # Query focada em Project Knowledge
POST /api/developer/query        # Query focada em Development Knowledge

# Chat (existente)
POST /api/chat

# Conversas (existente)
GET  /api/conversations
GET  /api/conversations/{id}
DELETE /api/conversations/{id}

# Documentos (existente, adaptar)
POST /api/documents/upload
```

## Fluxo RAG (Knowledge Platform)

```
Query Request
     │
     ▼
Embedding (Ollama nomic-embed-text)
     │
     ▼
Vector Search (pgvector)
     │
     ▼
Metadata Filtering (domain, category, source)
     │
     ▼
Similarity Threshold
     │
     ▼
Top-K Results
     │
     ▼
Context Builder (source attribution)
     │
     ▼
Prompt Builder (system + context + question)
     │
     ▼
LLM (Ollama qwen3)
     │
     ▼
Response com Sources + Confidence Levels
```

## Fluxo de Ingestão

```
Document + Metadata
     │
     ▼
Loader (identifica tipo)
     │
     ▼
Parser (Tika / text)
     │
     ▼
Metadata Extraction (domain, category, source, etc.)
     │
     ▼
Chunking (configurável: size, overlap)
     │
     ▼
Embedding (Ollama nomic-embed-text)
     │
     ▼
PostgreSQL + pgvector (com metadata JSON)
```

## Source Attribution

Toda resposta RAG inclui fontes:

```json
{
  "answer": "...",
  "confidenceLevel": "KNOWN",
  "sources": [
    {
      "fileName": "architecture.md",
      "domain": "DEVELOPMENT",
      "category": "ARCHITECTURE",
      "similarity": 0.91
    }
  ]
}
```

## Anti-Hallucination

Respostas classificadas por nível de confiança:

- **KNOWN** — informação encontrada na base de conhecimento
- **INFERENCE** — conclusão derivada das informações
- **SUGGESTION** — proposta criada pela IA
- **UNKNOWN** — informação não encontrada

## Frontend (React)

- SPA com React Router
- Páginas: Login, Chat, Knowledge Management, Document Upload
- Comunicação via REST API com JWT
- Responsivo (320px a 1920px)
- Dev server: Vite na porta 5173, proxy para backend :8080

## Infraestrutura (Docker Compose)

```
docker/docker-compose.yml

Services:
├── postgres     # pgvector/pgvector:pg16, porta 5432
├── ollama       # ollama/ollama:latest, porta 11434 (GPU opcional)
├── ollama-pull  # One-shot: baixa modelos configuráveis
├── backend      # Spring Boot API, porta 8080 (opcional para dev)
└── frontend     # Nginx + React build, porta 3000 (opcional para dev)
```

## Observabilidade

Logging estruturado no pipeline RAG:

```
QUERY_RECEIVED → EMBEDDING_CREATED → VECTOR_SEARCH_STARTED →
DOCUMENTS_RETRIEVED → CONTEXT_BUILT → LLM_REQUEST_STARTED →
LLM_RESPONSE_RECEIVED
```

Métricas registradas: domain, categories, topK, retrievedDocuments, similarityScores, retrievalLatency, llmLatency, totalLatency.

## Extensibilidade Futura

A arquitetura permite evoluir para (sem grandes refatorações):

- Multiple LLM/Embedding Providers
- Hybrid Search (vector + keyword)
- Reranking
- Document Versioning
- Git Integration / Repository Indexing
- MCP Integration
- AI Agents / Tool Calling
- Multi-tenant com controle de acesso por projeto

## Referências

- Design da Knowledge Platform (Backend): #[[file:.kiro/specs/backend/002-knowledge-platform/design.md]]
- Design da Knowledge Platform (Frontend): #[[file:.kiro/specs/frontend/002-knowledge-platform/design.md]]
- Configuração: #[[file:backend/src/main/resources/application.yml]]
- Docker: #[[file:docker/docker-compose.yml]]
