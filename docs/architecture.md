# Architecture

Veja documentação completa em: [.kiro/steering/architecture.md](../.kiro/steering/architecture.md)

## Resumo

AI Development Knowledge Platform — plataforma genérica de conhecimento para desenvolvimento de software.

```
Developer → React Frontend → Spring Boot API → LangChain4j → Ollama (LLM local)
                                    ↓
                          PostgreSQL + pgvector
```

### Componentes

- **backend/** — Spring Boot 3.3, Java 21, API REST pura
- **frontend/** — React 18+, TypeScript, Vite
- **docker/** — Docker Compose (PostgreSQL + Ollama)
- **docs/** — Documentação técnica

### Stack

| Componente | Tecnologia |
|-----------|-----------|
| LLM | Ollama (Qwen3) |
| Embeddings | Ollama (nomic-embed-text) |
| RAG Framework | LangChain4j |
| Vector Store | PostgreSQL + pgvector |
| Backend | Spring Boot |
| Frontend | React |
