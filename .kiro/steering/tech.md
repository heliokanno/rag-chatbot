# Technology Stack

Todo código gerado deve respeitar as regras definidas neste documento.

---

## Arquitetura

O projeto segue **Clean Architecture** em ambos backend e frontend.

**Regras gerais:**

- Dependências apontam sempre para dentro (domain → nada externo).
- Nenhuma regra de negócio depende de frameworks.
- Spring Boot permanece restrito às camadas externas.

---

## Backend

### Stack

| | |
|---|---|
| Linguagem | Java 21 |
| Framework | Spring Boot (versão estável mais recente) |
| Build | Maven (wrapper `mvnw`) |
| Banco de dados | PostgreSQL |
| Migrations | Flyway |
| Testes | JUnit 5 + Mockito + Testcontainers |

### Estrutura de camadas

```
domain/          # Entidades, Value Objects, regras de negócio, contratos
application/     # Use Cases, DTOs, serviços de aplicação
infrastructure/  # JPA, PostgreSQL, configurações, integrações externas
entrypoint/      # REST Controllers, Request/Response DTOs
```

### Convenções

- Casos de uso com responsabilidade única.
- Constructor injection obrigatório — field injection proibido.
- Evitar classes utilitárias estáticas.
- Preferir composição em vez de herança.

### APIs REST

Utilizar os verbos: `GET`, `POST`, `PUT`, `PATCH`, `DELETE`.

### Tratamento de erros

- Seguir padrão **RFC 7807 Problem Details**.
- Nunca retornar stack traces.

### Observabilidade

- Logs estruturados em toda operação crítica.
- Utilizar Micrometer.
- Preparar para futura integração com OpenTelemetry.

### Segurança

- Endpoints protegidos utilizam JWT.
- Senhas armazenadas com BCrypt — nunca em texto puro.

### Comandos

```bash
./mvnw spring-boot:run    # Iniciar servidor
./mvnw test               # Executar testes
./mvnw package            # Build de produção
```

---

## Frontend

### Stack

| | |
|---|---|
| Framework | React (versão estável mais recente) + TypeScript |
| Build | Vite |
| Roteamento | React Router |
| Dados remotos | TanStack Query |
| Formulários | React Hook Form + Zod |

### Estrutura de camadas

```
src/
├── domain/          # Entidades e contratos de domínio
│   ├── entities/    # Interfaces TypeScript
│   └── contracts/   # Interfaces de repositórios
├── application/     # Use Cases (por feature)
├── infrastructure/  # Clients HTTP, adaptadores de API, repositórios
│   ├── http/        # HTTP client base
│   └── repositories/
└── presentation/    # Pages, Components, Hooks
    └── <feature>/
        ├── pages/
        ├── components/
        └── hooks/
```

A camada de apresentação **nunca** acessa APIs diretamente — toda comunicação passa pelos use cases em `application/`.

### Convenções

- Estado remoto gerenciado pelo TanStack Query — evitar estado global desnecessário.
- Validações de formulário com Zod.
- Componentes pequenos e reutilizáveis — máximo 300 linhas.

### Comandos

```bash
npm run dev      # Iniciar servidor de desenvolvimento
npm run build    # Build de produção
npm test         # Executar testes
```

---

## Banco de dados

| | |
|---|---|
| SGBD | PostgreSQL |
| Migrations | Flyway |
| Chave primária | UUID v7 |

### Regras

- Toda alteração estrutural gera uma migration.
- Nunca alterar migrations já executadas.
- Todas as tabelas principais devem conter `created_at` e `updated_at` (e opcionalmente `created_by`, `updated_by`).

### Índices obrigatórios

Criar índices para: domain, category, user_id e campos usados em filtragem de embeddings.

Toda consulta usada em paginação deve ter índice adequado.

---

## Variáveis de ambiente

- Variáveis de ambiente em `.env` (nunca commitar segredos).
- Usar `.env.example` como template com as variáveis obrigatórias.

---

## Padrões de código

**Princípios:** SOLID, Clean Code, DRY, KISS.

### Nomes

- Classes com nomes de negócio — evitar nomes genéricos: `Manager`, `Helper`, `Util`, `Processor`.

### Métodos

- Responsabilidade única por método.
- Métodos acima de 30 linhas devem ser refatorados.

### Comentários

- Evitar comentários desnecessários — o código deve ser autoexplicativo.

### Diretrizes para geração de código por IA

- Priorizar legibilidade, manutenção e testabilidade.
- Evitar soluções complexas quando uma simples resolve o problema.
- Seguir estritamente a arquitetura definida neste documento.

---

## Testes

### Cobertura

- Mínimo: **80%**.
- Obrigatório: casos de uso, regras de negócio e serviços de domínio.

### Tipos por camada

| Camada | Ferramentas |
|---|---|
| Backend | JUnit 5 + Mockito (unitários), Testcontainers (integração) |
| Frontend | Vitest + React Testing Library |

### Regras

- Todo bug corrigido deve ter teste.
- Nenhuma funcionalidade nova entregue sem testes.
- Priorizar testes de comportamento, não de implementação.
