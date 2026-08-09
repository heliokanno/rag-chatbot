# AI Development Knowledge Platform

Plataforma genérica de conhecimento e assistência para desenvolvimento de software, utilizando RAG (Retrieval-Augmented Generation) para armazenar, organizar e consultar conhecimento de projetos.

Não acoplada a linguagem, framework ou domínio específico. Custo zero — execução 100% local com tecnologias open source.

## Arquitetura

```
                     Developer
                        │
                        ▼
                  React Frontend
                   (Vite + TS)
                        │
                        ▼ REST + JWT
                  Spring Boot API
                        │
             ┌──────────┴──────────┐
             │                     │
             ▼                     ▼
      Knowledge Services      Platform Services
      (RAG Pipeline)          (Auth, Chat, Conversations)
             │
             ▼
         LangChain4j
             │
      ┌──────┴──────┐
      │             │
      ▼             ▼
  PostgreSQL       Ollama
  + pgvector     (LLM local)
```

## Stack Tecnológica

| Componente | Tecnologia | Custo |
|-----------|-----------|-------|
| Backend | Spring Boot 3.3, Java 21 | Gratuito |
| Frontend | React 18+, TypeScript, Vite | Gratuito |
| RAG Framework | LangChain4j | Gratuito |
| LLM | Ollama (Qwen3 default) | Gratuito |
| Embeddings | Ollama (nomic-embed-text) | Gratuito |
| Vector Store | PostgreSQL + pgvector | Gratuito |
| Infra | Docker Compose | Gratuito |

## Estrutura do Projeto

```
rag-chatbot/
├── backend/        # Spring Boot API REST (Java 21, Maven)
├── frontend/       # React SPA (TypeScript, Vite)
├── docs/           # Documentação técnica e funcional
├── docker/         # Docker Compose e configs de infraestrutura
├── .kiro/          # Configuração Kiro (steering, specs)
└── README.md
```

## Quick Start

### Pré-requisitos

- Java 21 (JDK)
- Node.js 20+ e npm 9+
- Docker e Docker Compose

### 1. Subir a infraestrutura

```bash
cd docker
docker compose up -d

# Aguardar download dos modelos (primeira vez pode demorar)
docker compose logs -f ollama-pull
```

### 2. Subir o backend

```bash
cd backend
./mvnw spring-boot:run
```

API disponível em `http://localhost:8080`.

### 3. Subir o frontend

```bash
cd frontend
npm install
npm run dev
```

Aplicação disponível em `http://localhost:5173`.

## Conceito: Knowledge Domains

O conhecimento é organizado em dois domínios principais:

### Project Knowledge

Conhecimento específico do projeto/produto:

- Requirements, Business Rules, Use Cases
- Domain, Features, Workflows
- Integrations, API, Data Model

### Development Knowledge

Conhecimento técnico de implementação:

- Architecture, Specifications, Technical Decisions
- Source Code, Database, Migrations
- Tests, Infrastructure, CI/CD
- Documentation, Guidelines, Configuration

## API Endpoints

### Autenticação

```
POST /api/auth/register    # Criar conta
POST /api/auth/login       # Login (retorna JWT)
```

### Knowledge Platform

```
POST /api/knowledge/ingest    # Ingerir documento com metadata
POST /api/rag/query           # Query genérica com filtros
POST /api/project/query       # Query focada em Project Knowledge
POST /api/developer/query     # Query focada em Development Knowledge
```

### Chat e Conversas

```
POST   /api/chat                  # Enviar mensagem
GET    /api/conversations         # Listar conversas
GET    /api/conversations/{id}    # Ver mensagens
DELETE /api/conversations/{id}    # Deletar conversa
```

### Upload de Documentos

```
POST /api/documents/upload    # Upload simples (backward compat)
```

## Exemplo: Ingestão de Documento

```bash
curl -X POST http://localhost:8080/api/knowledge/ingest \
  -H "Authorization: Bearer <token>" \
  -F "file=@docs/architecture.md" \
  -F "domain=DEVELOPMENT" \
  -F "category=ARCHITECTURE" \
  -F "sourceType=MARKDOWN" \
  -F "project=rag-chatbot"
```

## Exemplo: Query com Filtros

```bash
curl -X POST http://localhost:8080/api/developer/query \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "question": "Como está estruturada a arquitetura do projeto?",
    "categories": ["ARCHITECTURE"],
    "topK": 5
  }'
```

Resposta:

```json
{
  "answer": "A arquitetura segue...",
  "confidenceLevel": "KNOWN",
  "sources": [
    {
      "fileName": "architecture.md",
      "domain": "DEVELOPMENT",
      "category": "ARCHITECTURE",
      "similarity": 0.92
    }
  ]
}
```

## Configuração

Todas as configurações são externalizáveis via variáveis de ambiente:

| Variável | Default | Descrição |
|----------|---------|-----------|
| `OLLAMA_BASE_URL` | `http://localhost:11434` | URL do Ollama |
| `OLLAMA_CHAT_MODEL` | `qwen3` | Modelo de chat |
| `OLLAMA_EMBEDDING_MODEL` | `nomic-embed-text` | Modelo de embedding |
| `DB_HOST` | `localhost` | Host do PostgreSQL |
| `DB_PORT` | `5432` | Porta do PostgreSQL |
| `DB_NAME` | `ragchatbot` | Nome do banco |
| `DB_USER` | `raguser` | Usuário do banco |
| `DB_PASSWORD` | `ragpass` | Senha do banco |
| `JWT_SECRET` | dev key | Segredo JWT |
| `RAG_CHUNK_SIZE` | `500` | Tamanho do chunk |
| `RAG_CHUNK_OVERLAP` | `50` | Overlap entre chunks |
| `RAG_TOP_K` | `5` | Resultados na busca vetorial |
| `RAG_SIMILARITY_THRESHOLD` | `0.6` | Score mínimo de similaridade |

## Documentação

- [Arquitetura](docs/architecture.md)
- [Pipeline RAG](docs/rag.md)
- [Knowledge Base](docs/knowledge-base.md)
- [Design Spec](.kiro/specs/knowledge-platform/design.md)
- [Requirements](.kiro/specs/knowledge-platform/requirements.md)
- [Tasks](.kiro/specs/knowledge-platform/tasks.md)

## Funcionalidades

- [x] Autenticação multi-usuário (JWT)
- [x] Chat com memória de conversa (PostgreSQL)
- [x] Upload de documentos (PDF, DOCX, TXT)
- [x] Vector store persistente (pgvector)
- [x] Isolamento de dados por usuário
- [x] Gerenciamento de conversas (CRUD)
- [ ] Knowledge Domains e Categories
- [ ] Pipeline de ingestão com metadata rica
- [ ] Embeddings via Ollama (nomic-embed-text)
- [ ] Source Attribution nas respostas
- [ ] Anti-hallucination (confidence levels)
- [ ] Endpoints especializados (rag/project/developer)
- [ ] Frontend React
- [ ] Observabilidade do pipeline RAG

## Licença

Este projeto é de uso pessoal/educacional.
