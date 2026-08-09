# Estrutura do Projeto

O projeto segue **Clean Architecture** com separação estrita entre backend e frontend.

Detalhamento em: `architecture.md`, `backend.md`, `frontend.md`.

## Backend (Java / Spring Boot)

```
backend/
└── src/
    ├── domain/                  # Entidades, Value Objects, contratos, regras de negócio
    ├── application/             # Use Cases, DTOs, serviços de aplicação
    ├── infrastructure/          # JPA, PostgreSQL, Flyway, integrações externas
    └── entrypoint/              # REST Controllers, Request/Response DTOs
```

Dependências apontam sempre para dentro (domain não depende de nada externo).

## Frontend (React / TypeScript)

```
frontend/
└── src/
    ├── domain/                  # Entidades e contratos de domínio
    │   ├── entities/            # Interfaces TypeScript
    │   └── contracts/           # Interfaces de repositórios
    ├── application/             # Use Cases (por feature)
    ├── infrastructure/          # Clients HTTP, adaptadores de API
    │   ├── http/                # HTTP client base com interceptors
    │   └── repositories/        # Implementações dos contratos
    └── presentation/            # Pages, Components, Hooks
        └── <feature>/
            ├── pages/
            ├── components/
            └── hooks/
```

A camada de apresentação nunca acessa APIs diretamente — toda comunicação passa pelos use cases em `application/`.

## Docker e Ambiente

```
docker/
├── docker-compose.yml           # Orquestração de containers para desenvolvimento local
├── docker-compose.test.yml      # Configuração específica para ambiente de testes
└── <outras configurações>       # Dockerfiles, scripts de inicialização, etc.
```

Toda configuração relacionada a Docker Compose, containers de teste e ambiente de desenvolvimento local deve ficar no diretório `docker/`.

## Banco de dados

```
migrations/
└── V{versão}__{descricao}.sql   # Flyway — nunca alterar migrations já executadas
```

## Convenções de Nomenclatura

| Contexto | Convenção | Exemplo |
|---|---|---|
| Arquivos | kebab-case | `chat-message.tsx`, `query-service.ts` |
| Classes / Componentes | PascalCase | `ChatMessage`, `KnowledgeRetriever` |
| Variáveis / funções | camelCase | `sendMessage`, `confidenceLevel` |
| Constantes | UPPER_SNAKE_CASE | `DEFAULT_TOP_K` |
| Tabelas / colunas | snake_case | `knowledge_documents`, `segment_count` |
| Chaves primárias | UUID v7 | `id UUID DEFAULT gen_random_uuid()` |

## Idioma

- Todo código-fonte em **inglês** (classes, métodos, variáveis, tabelas, colunas, arquivos, endpoints).
- Comentários, commits e documentação em **português**.
- Conforme definido em `language-conventions.md`.
