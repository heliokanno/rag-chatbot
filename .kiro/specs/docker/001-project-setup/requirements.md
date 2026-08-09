# Requirements: Docker Project Setup

## Introduction

Configuração do Docker Compose no diretório `docker/` para suportar o monorepo. Serviços de infraestrutura (PostgreSQL + Ollama) para desenvolvimento, com profiles opcionais para backend e frontend containerizados.

---

## Requirements

### Requirement 1: Estrutura

1. O arquivo `docker-compose.yml` DEVE residir em `docker/`.
2. O diretório `docker/` DEVE conter configs auxiliares (ex: `nginx/` para frontend em produção).
3. `cd docker && docker compose up -d` DEVE subir toda a infraestrutura necessária para desenvolvimento.

### Requirement 2: PostgreSQL + pgvector

1. Imagem: `pgvector/pgvector:pg16`.
2. Porta: 5432.
3. Variáveis: `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` configuráveis com defaults.
4. Volume nomeado `postgres_data` para persistência.
5. Healthcheck com `pg_isready`.
6. Restart policy: `unless-stopped`.

### Requirement 3: Ollama

1. Imagem: `ollama/ollama:latest`.
2. Porta: 11434.
3. Volume nomeado `ollama_data` para persistência de modelos.
4. Suporte a GPU NVIDIA (bloco `deploy.resources` opcional).
5. DEVE funcionar sem GPU (CPU fallback).
6. Restart policy: `unless-stopped`.

### Requirement 4: Model Pull

1. Serviço one-shot `ollama-pull` que baixa modelos ao iniciar.
2. Modelos DEVEM ser configuráveis via variáveis de ambiente: `OLLAMA_CHAT_MODEL`, `OLLAMA_EMBEDDING_MODEL`.
3. Defaults: `qwen3` (chat), `nomic-embed-text` (embedding).
4. DEVE aguardar Ollama estar disponível antes de baixar.
5. Restart policy: `no`.

### Requirement 5: Profiles

1. Profile `full` DEVE incluir serviços `backend` e `frontend` containerizados.
2. `docker compose up -d` (sem profile) DEVE subir apenas infra (PostgreSQL + Ollama).
3. `docker compose --profile full up -d` DEVE subir tudo.
4. Backend: porta 8080, depende de `postgres` (service_healthy).
5. Frontend: porta 3000, depende de `backend`.

### Requirement 6: Configurabilidade

1. Todas as credenciais DEVEM ter defaults para desenvolvimento.
2. Variáveis de ambiente DEVEM ser lidas de arquivo `.env` quando presente.
3. Nenhum secret hardcoded sem possibilidade de override.

### Requirement 7: Documentação Inline

1. O docker-compose DEVE conter comentários explicando cada serviço.
2. Instruções para remover bloco GPU se não houver NVIDIA.
