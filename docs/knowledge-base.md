# Knowledge Base

## Conceito

O sistema organiza conhecimento em dois domínios principais, permitindo consultas filtradas por contexto.

## Domínios

### PROJECT — Conhecimento do Projeto/Produto

Informações sobre o quê o sistema faz:

| Categoria | Descrição |
|-----------|-----------|
| REQUIREMENTS | Requisitos funcionais e não-funcionais |
| BUSINESS_RULES | Regras de negócio |
| USE_CASES | Casos de uso |
| DOMAIN | Modelo de domínio |
| FEATURES | Funcionalidades |
| WORKFLOWS | Fluxos de processo |
| INTEGRATIONS | Integrações externas |
| API | Contratos de API |
| DATA_MODEL | Modelo de dados |

### DEVELOPMENT — Conhecimento Técnico

Informações sobre como o sistema é implementado:

| Categoria | Descrição |
|-----------|-----------|
| ARCHITECTURE | Decisões arquiteturais |
| SPECIFICATIONS | Especificações técnicas |
| TECHNICAL_DECISIONS | ADRs e decisões |
| SOURCE_CODE | Código-fonte documentado |
| DATABASE | Schema e queries |
| MIGRATIONS | Migrações de banco |
| API | Documentação de endpoints |
| TESTS | Estratégia e exemplos de teste |
| INFRASTRUCTURE | Infra e deploy |
| CI_CD | Pipelines de CI/CD |
| DOCUMENTATION | Documentação geral |
| GUIDELINES | Convenções e padrões |
| CONFIGURATION | Configurações |

## Estrutura Lógica

```
knowledge/
├── project/
│   ├── requirements/
│   ├── business-rules/
│   ├── use-cases/
│   ├── domain/
│   ├── features/
│   ├── workflows/
│   ├── integrations/
│   ├── api/
│   └── data-model/
└── development/
    ├── architecture/
    ├── specifications/
    ├── technical-decisions/
    ├── source-code/
    ├── database/
    ├── migrations/
    ├── api/
    ├── tests/
    ├── infrastructure/
    ├── ci-cd/
    ├── documentation/
    ├── guidelines/
    └── configuration/
```

## Extensibilidade

A arquitetura permite adicionar novos domínios sem refatoração:

- ORGANIZATION
- TEAM
- PRODUCT
- TECHNOLOGY
- PROCESS

## Metadata

Cada documento ingerido carrega metadata que permite filtragem precisa:

**Obrigatório:** domain, category, sourceType, fileName, user_id, createdAt

**Opcional:** filePath, project, version, branch, commit, module, package, class, method, language
