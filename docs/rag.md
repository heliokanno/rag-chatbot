# RAG Pipeline

## Visão Geral

O pipeline RAG (Retrieval-Augmented Generation) permite que a IA responda perguntas com base em documentos previamente ingeridos, reduzindo alucinações e garantindo source attribution.

## Fluxo de Ingestão

```
Document + Metadata
     │
     ▼
Loader (identifica tipo: MD, TXT, PDF, DOCX)
     │
     ▼
Parser (Apache Tika / texto direto)
     │
     ▼
Metadata Extraction (domain, category, source, etc.)
     │
     ▼
Chunking (configurável: chunk-size, chunk-overlap)
     │
     ▼
Embedding (Ollama nomic-embed-text → 768 dimensões)
     │
     ▼
PostgreSQL + pgvector (com metadata JSON)
```

## Fluxo de Consulta

```
Query + Filtros opcionais (domain, category, topK)
     │
     ▼
Embedding da query (mesmo modelo)
     │
     ▼
Vector Search (pgvector similarity)
     │
     ▼
Metadata Filtering (domain, category, user_id)
     │
     ▼
Similarity Threshold (default: 0.6)
     │
     ▼
Top-K resultados (default: 5)
     │
     ▼
Context Builder (formata com sources)
     │
     ▼
Prompt Builder (system + context + question)
     │
     ▼
LLM (Ollama)
     │
     ▼
Response com sources + confidence level
```

## Configuração

| Parâmetro | Variável | Default |
|-----------|----------|---------|
| Chunk size | `RAG_CHUNK_SIZE` | 500 |
| Chunk overlap | `RAG_CHUNK_OVERLAP` | 50 |
| Top-K | `RAG_TOP_K` | 5 |
| Similarity threshold | `RAG_SIMILARITY_THRESHOLD` | 0.6 |
| Embedding model | `OLLAMA_EMBEDDING_MODEL` | nomic-embed-text |
| Chat model | `OLLAMA_CHAT_MODEL` | qwen3 |

## Anti-Hallucination

Respostas classificadas por confidence level:

- **KNOWN** — informação encontrada diretamente no contexto
- **INFERENCE** — conclusão derivada do contexto
- **SUGGESTION** — proposta além do contexto
- **UNKNOWN** — informação não encontrada
