# Requirements: Docker Project Setup

## Introduction

Configuração do Docker Compose no diretório `docker/` para suportar o monorepo. Serviços de infraestrutura (PostgreSQL + Ollama) para desenvolvimento, com profiles opcionais para backend e frontend containerizados.

---

## Requirements

### Estrutura

WHEN organizing Docker configuration in the monorepo
THE SYSTEM SHALL place `docker-compose.yml` inside `docker/`

WHEN auxiliary configs are needed (e.g., nginx for production frontend)
THE SYSTEM SHALL store them inside `docker/`

WHEN a developer runs `cd docker && docker compose up -d`
THE SYSTEM SHALL start all infrastructure needed for development

### PostgreSQL + pgvector

WHEN starting the PostgreSQL service
THE SYSTEM SHALL use image `pgvector/pgvector:pg16`

WHEN exposing PostgreSQL
THE SYSTEM SHALL use port 5432

WHEN configuring PostgreSQL
THE SYSTEM SHALL read `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` from environment with defaults

WHEN persisting PostgreSQL data
THE SYSTEM SHALL use a named volume `postgres_data`

WHEN checking PostgreSQL health
THE SYSTEM SHALL use `pg_isready` healthcheck

WHEN PostgreSQL stops unexpectedly
THE SYSTEM SHALL restart automatically (unless-stopped policy)

### Ollama

WHEN starting the Ollama service
THE SYSTEM SHALL use image `ollama/ollama:latest`

WHEN exposing Ollama
THE SYSTEM SHALL use port 11434

WHEN persisting Ollama models
THE SYSTEM SHALL use a named volume `ollama_data`

WHEN NVIDIA GPU is available
THE SYSTEM SHALL support GPU acceleration via `deploy.resources` block

WHEN no GPU is available
THE SYSTEM SHALL fall back to CPU execution

WHEN Ollama stops unexpectedly
THE SYSTEM SHALL restart automatically (unless-stopped policy)

### Model Pull

WHEN starting the infrastructure
THE SYSTEM SHALL run a one-shot `ollama-pull` service that downloads models

WHEN configuring which models to download
THE SYSTEM SHALL read from `OLLAMA_CHAT_MODEL` (default: `qwen3`) and `OLLAMA_EMBEDDING_MODEL` (default: `nomic-embed-text`)

WHEN downloading models
THE SYSTEM SHALL wait for Ollama to be available before pulling

WHEN model download completes
THE SYSTEM SHALL NOT restart (restart policy: no)

### Profiles

WHEN using profile `full`
THE SYSTEM SHALL include containerized `backend` and `frontend` services

WHEN running `docker compose up -d` without profile
THE SYSTEM SHALL start only infrastructure (PostgreSQL + Ollama)

WHEN running `docker compose --profile full up -d`
THE SYSTEM SHALL start all services including application containers

WHEN starting the backend container
THE SYSTEM SHALL expose port 8080 and depend on postgres (service_healthy)

WHEN starting the frontend container
THE SYSTEM SHALL expose port 3000 and depend on backend

### Configurabilidade

WHEN setting credentials for development
THE SYSTEM SHALL provide defaults for all values

WHEN a `.env` file is present
THE SYSTEM SHALL read environment variables from it

WHEN configuring secrets
THE SYSTEM SHALL always allow override via environment variables (no hardcoded secrets without override)

### Documentação Inline

WHEN writing docker-compose.yml
THE SYSTEM SHALL include comments explaining each service

WHEN GPU support is configured
THE SYSTEM SHALL include instructions for removing the GPU block if NVIDIA is not available
