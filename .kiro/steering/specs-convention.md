# Convenção de Specs

## Estrutura

Specs são organizadas em subdiretórios por componente do monorepo, com prefixo numérico cronológico:

```
.kiro/specs/
├── backend/
│   ├── 001-project-setup/
│   ├── 002-knowledge-platform/
│   └── 003-proxima-feature/
├── frontend/
│   ├── 001-project-setup/
│   ├── 002-knowledge-platform/
│   └── ...
└── docker/
    ├── 001-project-setup/
    └── ...
```

## Subdiretórios

| Diretório | Escopo |
|-----------|--------|
| `backend/` | Specs que afetam o Spring Boot API (Java, configs, endpoints, services) |
| `frontend/` | Specs que afetam o React SPA (componentes, páginas, hooks, services) |
| `docker/` | Specs que afetam infraestrutura Docker (compose, Dockerfiles, configs) |

## Nomenclatura

```
{NNN}-{nome-em-kebab-case}/
```

- `NNN` — prefixo numérico de 3 dígitos, sequencial por subdiretório
- `nome-em-kebab-case` — nome descritivo curto da feature/task
- Cada spec DEVE conter exatamente 3 arquivos

## Arquivos Obrigatórios

Toda spec contém:

| Arquivo | Conteúdo |
|---------|----------|
| `requirements.md` | O quê: requisitos com acceptance criteria |
| `design.md` | Como: decisões técnicas, componentes, interfaces, diagramas |
| `tasks.md` | Passos: checklist de implementação com referências aos requirements |

## Regras

1. **Cronologia**: o número define a ordem de implementação dentro do subdiretório.
2. **Independência**: uma spec no `backend/` não deve conter tasks de frontend e vice-versa. Se uma feature cruza componentes, criar specs separadas em cada subdiretório com o mesmo nome.
3. **Pré-requisitos**: documentar dependências entre specs no topo de `tasks.md` (ex: "Pré-requisito: backend/001-project-setup concluído").
4. **Status**: usar `[x]` para tasks concluídas no `tasks.md`. Quando todas estiverem completas, adicionar `Status: **COMPLETED**` no topo de `design.md`.
5. **Próximo número**: ao criar nova spec, usar o próximo número disponível no subdiretório (ex: se existe 002, a próxima é 003).
6. **Escopo transversal**: specs que afetam múltiplos componentes devem ter uma entrada em cada subdiretório relevante. Exemplo: "knowledge-platform" existe em `backend/002` e `frontend/002`.

## Exemplos de Quando Criar em Cada Subdiretório

### backend/

- Novo endpoint ou controller
- Novo service ou pipeline
- Alteração de entidades/migrations
- Configuração de segurança
- Integração com serviço externo

### frontend/

- Nova página ou rota
- Novos componentes ou hooks
- Integração com nova API
- Alteração de layout/navegação

### docker/

- Novo serviço no compose
- Alteração de configuração de infra
- Novo Dockerfile
- Mudança de volumes/networks/profiles
