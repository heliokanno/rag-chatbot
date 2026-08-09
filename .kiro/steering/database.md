# Banco de Dados e Migrações

## PostgreSQL

- Versão: PostgreSQL 16 com extensão pgvector
- Imagem Docker: `pgvector/pgvector:pg16`
- Banco: `ragchatbot`
- Usuário: `raguser` / Senha: `ragpass` (apenas desenvolvimento)
- Porta: 5432

## Flyway

- Migrações em: `backend/src/main/resources/db/migration/`
- Habilitado automaticamente no startup
- JPA `ddl-auto: validate` — Hibernate apenas valida o schema, nunca altera
- Toda alteração de schema deve ser feita via migração Flyway

### Convenção de Nomes

```
V{número}__descricao_em_snake_case.sql
```

Migrações existentes (V1–V5, da plataforma original):
- `V1__create_users_table.sql`
- `V2__create_conversations_table.sql`
- `V3__create_messages_table.sql`
- `V4__create_documents_table.sql`
- `V5__enable_pgvector_extension.sql`

Novas migrações (a partir de V6):
- `V6__alter_timestamp_to_timestamptz.sql`

Migrações futuras (Knowledge Platform):
- `V7__create_knowledge_documents_table.sql`
- `V8__update_embeddings_metadata.sql`

### Regras para Novas Migrações

- Sempre incrementar o número da versão sequencialmente
- Usar dois underscores (`__`) entre versão e descrição
- Escrever SQL puro (não usar abstrações do Flyway)
- Incluir `IF NOT EXISTS` quando apropriado para idempotência
- Nunca alterar uma migração já aplicada — criar nova migração para correções
- Testar a migração localmente antes de commitar

## Tabelas do Sistema (Existentes)

| Tabela | Descrição |
|--------|-----------|
| `users` | Usuários da plataforma (id, username, password_hash, created_at) |
| `conversations` | Conversas por usuário (id UUID, user_id, created_at, last_message_at) |
| `messages` | Mensagens de chat (id, conversation_id, role, content, created_at) |
| `documents` | Registro de documentos ingeridos por upload (id, user_id, filename, segment_count, ingested_at) |
| `embeddings` | Tabela gerenciada pelo LangChain4j PgVector (embedding_id, embedding, text, metadata) |

## Tabelas Novas (Knowledge Platform)

| Tabela | Descrição |
|--------|-----------|
| `knowledge_documents` | Registro de documentos de conhecimento com metadata rica |

### `knowledge_documents`

```sql
CREATE TABLE IF NOT EXISTS knowledge_documents (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         BIGINT REFERENCES users(id),
    filename        VARCHAR(500) NOT NULL,
    file_path       VARCHAR(1000),
    domain          VARCHAR(50) NOT NULL,
    category        VARCHAR(50) NOT NULL,
    source_type     VARCHAR(50) NOT NULL,
    document_type   VARCHAR(50),
    language        VARCHAR(20),
    project         VARCHAR(100),
    version         VARCHAR(50),
    segment_count   INTEGER NOT NULL DEFAULT 0,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE(user_id, filename, domain, category)
);

CREATE INDEX idx_knowledge_docs_domain ON knowledge_documents(domain);
CREATE INDEX idx_knowledge_docs_category ON knowledge_documents(category);
CREATE INDEX idx_knowledge_docs_user ON knowledge_documents(user_id);
```

## Metadata nos Embeddings

Todo chunk armazenado no pgvector carrega metadata JSON com no mínimo:

```json
{
  "user_id": "1",
  "domain": "DEVELOPMENT",
  "category": "ARCHITECTURE",
  "source": "architecture.md",
  "source_type": "MARKDOWN",
  "file_path": "knowledge/development/architecture/architecture.md",
  "document_type": "TECHNICAL",
  "project": "rag-chatbot",
  "created_at": "2026-08-09T10:00:00Z"
}
```

Campos opcionais quando aplicável:

```json
{
  "version": "1.0",
  "branch": "main",
  "commit": "abc1234",
  "module": "backend",
  "package": "com.example.ragchatbot.service",
  "class": "ChatbotService",
  "method": "chat",
  "language": "java"
}
```

## Consultas Suportadas por Metadata

A estrutura de metadata permite filtrar embeddings por:

```
- domain = 'PROJECT'
- domain = 'DEVELOPMENT'
- category = 'ARCHITECTURE'
- category = 'BUSINESS_RULES'
- source_type = 'MARKDOWN'
- project = 'rag-chatbot'
- user_id = '1' (isolamento de dados)
```

Combinações (AND):
```
domain = 'DEVELOPMENT' AND category = 'SOURCE_CODE'
domain = 'PROJECT' AND category = 'BUSINESS_RULES' AND user_id = '1'
```

## Convenções de Schema

- Primary keys: `id` (BIGSERIAL para Long, UUID para documents/conversations)
- Foreign keys: `{tabela_referenciada}_id` com `ON DELETE CASCADE` onde apropriado
- Timestamps: tipo `TIMESTAMPTZ`, default `NOW()`
- Strings: `VARCHAR(n)` com tamanho explícito
- Enums armazenados como `VARCHAR` (não usar tipo ENUM do PostgreSQL para flexibilidade)
- Índices: criar para colunas usadas em WHERE/JOIN frequentes

## pgvector

- Extensão habilitada via migração `V5`
- Tabela `embeddings` criada automaticamente pelo `PgVectorEmbeddingStore` (flag `createTable: true`)
- Dimensão dos vetores: depende do modelo de embedding configurado
  - nomic-embed-text (Ollama): 768 dimensões
  - AllMiniLmL6V2 (local): 384 dimensões
- Metadata JSON armazena domain, category, source, user_id e campos adicionais

## Conexão

```yaml
spring:
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:ragchatbot}
    username: ${DB_USER:raguser}
    password: ${DB_PASSWORD:ragpass}
  jpa:
    hibernate:
      ddl-auto: validate
    open-in-view: false
```

- `open-in-view: false` — evita lazy loading acidental em controllers
- Usar `@Transactional` explicitamente nos services quando necessário
- Todas as configurações de conexão externalizadas via variáveis de ambiente
