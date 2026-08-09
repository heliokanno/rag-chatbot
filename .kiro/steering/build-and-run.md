# Build e Execução

## Pré-requisitos

- Java 21 (JDK)
- Node.js 20+ e npm 9+
- Docker e Docker Compose
- Não é necessário instalar Maven — usar o wrapper `backend/mvnw`

## Estrutura do Monorepo

```
rag-chatbot/
├── backend/        # Spring Boot API
│   ├── mvnw
│   ├── pom.xml
│   └── src/
├── frontend/       # React SPA
│   ├── package.json
│   ├── vite.config.ts
│   └── src/
├── docs/           # Documentação
├── docker/         # Docker Compose e configs
│   ├── docker-compose.yml
│   └── nginx/      # Config nginx para produção (opcional)
├── .kiro/
└── README.md
```

---

## Subindo a Infraestrutura

```bash
# Subir PostgreSQL (pgvector) e Ollama
cd docker && docker compose up -d

# Verificar se os serviços estão healthy
docker compose ps

# Ver logs do Ollama (download de modelos pode demorar)
docker compose logs -f ollama-pull

# Parar tudo
docker compose down

# Parar e remover volumes (reset completo do banco)
docker compose down -v
```

### Serviços do Docker Compose

| Serviço | Porta | Descrição |
|---------|-------|-----------|
| `postgres` | 5432 | PostgreSQL 16 + pgvector |
| `ollama` | 11434 | Servidor Ollama (LLM + Embeddings) |
| `ollama-pull` | — | One-shot: baixa modelos configuráveis |

---

## Backend

### Comandos de Build

```bash
cd backend

# Compilar o projeto
./mvnw compile

# Compilar sem rodar testes
./mvnw package -DskipTests

# Build completo com testes
./mvnw package

# Limpar artefatos
./mvnw clean
```

### Executando

```bash
cd backend

# Modo desenvolvimento
./mvnw spring-boot:run

# Ou executar o JAR diretamente
java -jar target/rag-chatbot-0.0.1-SNAPSHOT.jar
```

O backend roda em `http://localhost:8080`.

### Variáveis de Ambiente (Backend)

| Variável | Default | Descrição |
|----------|---------|-----------|
| `DB_HOST` | `localhost` | Host do PostgreSQL |
| `DB_PORT` | `5432` | Porta do PostgreSQL |
| `DB_NAME` | `ragchatbot` | Nome do banco |
| `DB_USER` | `raguser` | Usuário do banco |
| `DB_PASSWORD` | `ragpass` | Senha do banco |
| `OLLAMA_BASE_URL` | `http://localhost:11434` | URL base do Ollama |
| `OLLAMA_CHAT_MODEL` | `qwen3` | Modelo de chat |
| `OLLAMA_EMBEDDING_MODEL` | `nomic-embed-text` | Modelo de embedding |
| `JWT_SECRET` | chave dev hardcoded | Segredo JWT (obrigatório em produção) |
| `RAG_CHUNK_SIZE` | `500` | Tamanho do chunk em caracteres |
| `RAG_CHUNK_OVERLAP` | `50` | Overlap entre chunks |
| `RAG_TOP_K` | `5` | Número máximo de resultados na busca vetorial |
| `RAG_SIMILARITY_THRESHOLD` | `0.6` | Score mínimo de similaridade |

### Testes (Backend)

```bash
cd backend

# Rodar todos os testes (requer Docker para Testcontainers)
./mvnw test

# Sem testes de integração
./mvnw test -Dtest="!*IntegrationTest"
```

---

## Frontend

### Setup Inicial

```bash
cd frontend

# Instalar dependências
npm install
```

### Desenvolvimento

```bash
cd frontend

# Dev server com hot-reload (porta 5173)
npm run dev

# O Vite faz proxy de /api/* para http://localhost:8080
```

### Build de Produção

```bash
cd frontend

# Gerar build em dist/
npm run build

# Preview do build de produção
npm run preview
```

### Testes (Frontend)

```bash
cd frontend

# Rodar testes
npm test

# Watch mode
npm run test:watch

# Coverage
npm run test:coverage
```

### Variáveis de Ambiente (Frontend)

| Variável | Default | Descrição |
|----------|---------|-----------|
| `VITE_API_URL` | `http://localhost:8080` | URL base da API (dev) |

---

## Ordem de Startup (Desenvolvimento)

1. `cd docker && docker compose up -d` — subir PostgreSQL e Ollama
2. Aguardar `ollama-pull` finalizar (modelos baixados)
3. `cd backend && ./mvnw spring-boot:run` — API na porta 8080
4. `cd frontend && npm run dev` — React na porta 5173

## Ordem de Startup (Docker Compose Completo)

```bash
cd docker && docker compose --profile full up -d
```

Isso sobe todos os serviços incluindo backend e frontend containerizados.

---

## Docker Compose (Desenvolvimento vs Produção)

### Desenvolvimento (default)

Sobe apenas infra (PostgreSQL + Ollama). Backend e frontend rodam localmente:

```bash
cd docker && docker compose up -d
```

### Produção/Demo (profile full)

Sobe tudo containerizado:

```bash
cd docker && docker compose --profile full up -d
```

| Serviço | Porta | Profile |
|---------|-------|---------|
| `postgres` | 5432 | default |
| `ollama` | 11434 | default |
| `ollama-pull` | — | default |
| `backend` | 8080 | full |
| `frontend` | 3000 | full |

---

## Troubleshooting

| Problema | Solução |
|----------|---------|
| Flyway migration checksum mismatch | `cd docker && docker compose down -v` e recriar o banco |
| Ollama connection refused | Verificar se o container está UP e modelos foram baixados |
| Port 5432 already in use | Parar PostgreSQL local ou alterar porta no docker-compose |
| OutOfMemoryError com Ollama | Modelos LLM consomem muita RAM; mínimo 8GB recomendado |
| GPU não detectada pelo Ollama | Remover bloco `deploy.resources` do docker-compose para rodar em CPU |
| CORS error no frontend | Verificar se backend está com CORS configurado para `http://localhost:5173` |
| Frontend não conecta na API | Verificar `VITE_API_URL` e que o backend está rodando |
| Embedding dimension mismatch | Verificar se o modelo configurado gera vetores com a dimensão correta na tabela |

---

## Configuração (application.yml)

Todas as configurações são externalizáveis via variáveis de ambiente:

```yaml
# LLM
ollama:
  base-url: ${OLLAMA_BASE_URL:http://localhost:11434}
  chat-model: ${OLLAMA_CHAT_MODEL:qwen3}
  embedding-model: ${OLLAMA_EMBEDDING_MODEL:nomic-embed-text}

# RAG
rag:
  chunk-size: ${RAG_CHUNK_SIZE:500}
  chunk-overlap: ${RAG_CHUNK_OVERLAP:50}
  top-k: ${RAG_TOP_K:5}
  similarity-threshold: ${RAG_SIMILARITY_THRESHOLD:0.6}

# Database
spring.datasource:
  url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:ragchatbot}
  username: ${DB_USER:raguser}
  password: ${DB_PASSWORD:ragpass}
```
