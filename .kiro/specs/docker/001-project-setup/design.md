# Design: Docker Project Setup

## Overview

Docker Compose atualizado em `docker/docker-compose.yml` com modelos configuráveis, profiles para containerização completa, e suporte a GPU opcional.

## Estrutura

```
docker/
├── docker-compose.yml      # Orquestração de serviços
├── .env.example            # Template de variáveis de ambiente
└── nginx/
    └── default.conf        # Nginx config para frontend em produção (profile full)
```

## docker-compose.yml

```yaml
services:
  # === INFRAESTRUTURA (default profile) ===

  postgres:
    image: pgvector/pgvector:pg16
    container_name: rag-postgres
    environment:
      POSTGRES_DB: ${DB_NAME:-ragchatbot}
      POSTGRES_USER: ${DB_USER:-raguser}
      POSTGRES_PASSWORD: ${DB_PASSWORD:-ragpass}
    ports:
      - "${DB_PORT:-5432}:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ${DB_USER:-raguser} -d ${DB_NAME:-ragchatbot}"]
      interval: 5s
      timeout: 5s
      retries: 5
    restart: unless-stopped

  ollama:
    image: ollama/ollama:latest
    container_name: rag-ollama
    ports:
      - "11434:11434"
    volumes:
      - ollama_data:/root/.ollama
    # GPU NVIDIA (remover bloco se não tiver GPU):
    deploy:
      resources:
        reservations:
          devices:
            - driver: nvidia
              count: all
              capabilities: [gpu]
    restart: unless-stopped

  ollama-pull:
    image: ollama/ollama:latest
    container_name: rag-ollama-pull
    depends_on:
      - ollama
    entrypoint: >
      sh -c "
        sleep 5 &&
        ollama pull ${OLLAMA_CHAT_MODEL:-qwen3} &&
        ollama pull ${OLLAMA_EMBEDDING_MODEL:-nomic-embed-text} &&
        echo 'Models downloaded successfully!'
      "
    environment:
      - OLLAMA_HOST=http://ollama:11434
    restart: "no"

  # === APLICAÇÃO (profile: full) ===

  backend:
    build:
      context: ../backend
      dockerfile: Dockerfile
    container_name: rag-backend
    profiles: ["full"]
    ports:
      - "8080:8080"
    depends_on:
      postgres:
        condition: service_healthy
      ollama:
        condition: service_started
    environment:
      - DB_HOST=postgres
      - DB_PORT=5432
      - DB_NAME=${DB_NAME:-ragchatbot}
      - DB_USER=${DB_USER:-raguser}
      - DB_PASSWORD=${DB_PASSWORD:-ragpass}
      - OLLAMA_BASE_URL=http://ollama:11434
      - OLLAMA_CHAT_MODEL=${OLLAMA_CHAT_MODEL:-qwen3}
      - OLLAMA_EMBEDDING_MODEL=${OLLAMA_EMBEDDING_MODEL:-nomic-embed-text}
      - JWT_SECRET=${JWT_SECRET:-dev-secret-key-change-in-production}
      - CORS_ALLOWED_ORIGINS=http://localhost:3000,http://frontend:80
    restart: unless-stopped

  frontend:
    build:
      context: ../frontend
      dockerfile: Dockerfile
    container_name: rag-frontend
    profiles: ["full"]
    ports:
      - "3000:80"
    depends_on:
      - backend
    restart: unless-stopped

volumes:
  postgres_data:
  ollama_data:
```

## .env.example

```bash
# Database
DB_NAME=ragchatbot
DB_USER=raguser
DB_PASSWORD=ragpass
DB_PORT=5432

# Ollama
OLLAMA_CHAT_MODEL=qwen3
OLLAMA_EMBEDDING_MODEL=nomic-embed-text

# JWT
JWT_SECRET=your-256-bit-secret-key-here

# CORS
CORS_ALLOWED_ORIGINS=http://localhost:5173,http://localhost:3000
```

## nginx/default.conf

```nginx
server {
    listen 80;
    root /usr/share/nginx/html;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }

    location /api/ {
        proxy_pass http://backend:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    }
}
```
