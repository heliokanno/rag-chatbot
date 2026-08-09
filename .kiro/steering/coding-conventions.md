# Convenções de Código

## Estrutura do Projeto (Monorepo)

```
rag-chatbot/
├── backend/        # Spring Boot API (Java 21, Maven)
├── frontend/       # React (TypeScript, Vite)
├── docs/           # Documentação técnica e funcional
├── docker/         # docker-compose.yml e configs de infra
├── .kiro/          # Configuração Kiro (steering, specs, hooks)
└── README.md       # Overview do projeto
```

---

## Backend (Java / Spring Boot)

### Linguagem e Framework

- Java 21 com Spring Boot 3.3.x
- LangChain4j 0.36.x para integração com LLM e RAG
- Maven como build tool (usar `backend/mvnw` wrapper)
- O backend é uma API REST pura — não serve frontend

### Estilo de Código

#### Geral

- Não usar Lombok — getters, setters e construtores são escritos manualmente
- Usar `record` para DTOs (requests e responses)
- Usar `private static final` para constantes de classe
- Logging via SLF4J (`LoggerFactory.getLogger(NomeDaClasse.class)`)
- Javadoc em métodos públicos relevantes

#### Injeção de Dependências

- Sempre usar injeção via construtor (constructor injection)
- Não usar `@Autowired` em campos
- Um construtor por classe de serviço/controlador com todas as dependências

#### Controllers

- Anotar com `@RestController` e `@RequestMapping` no nível da classe
- Retornar `ResponseEntity<T>` nos métodos de endpoint
- Usar `@AuthenticationPrincipal User user` para obter o usuário autenticado
- Validação manual com exceções customizadas (não usar `@Valid` com Bean Validation em DTOs simples)

#### Services

- Anotar com `@Service`
- Usar `@Transactional` quando a operação envolve múltiplas escritas
- Lançar exceções customizadas do pacote `domain.exception` para erros de negócio
- Tratar exceções externas (ex: LLM indisponível) com `ServiceUnavailableException`

#### Entities

- Usar anotações Jakarta Persistence (`jakarta.persistence.*`)
- Definir explicitamente `@Table(name = "...")` e `@Column(name = "...", ...)`
- Usar `Instant` para campos de timestamp
- IDs com `@GeneratedValue(strategy = GenerationType.IDENTITY)` para Long, ou UUID gerado pela aplicação

#### Exceções

- Exceções de negócio ficam em `com.example.ragchatbot.domain.exception`
- Handler global em `GlobalExceptionHandler` com `@RestControllerAdvice`
- Mapear exceções para HTTP status codes específicos (400, 404, 409, 413, 415, 422, 503)

### Estrutura de Pacotes (Backend — Clean Architecture)

```
backend/src/main/java/com/example/ragchatbot/
├── domain/                  # Regras de negócio puras
│   ├── entity/              # @Entity classes JPA
│   └── exception/           # Exceções de negócio customizadas
├── application/             # Casos de uso e orquestração
│   ├── dto/                 # Records para request/response
│   └── service/             # Lógica de negócio (services)
├── infrastructure/          # Implementações externas
│   ├── config/              # @Configuration beans (CORS, Ollama, RAG)
│   ├── exception/           # GlobalExceptionHandler (@RestControllerAdvice)
│   ├── persistence/         # Spring Data JPA repositories
│   └── security/            # Spring Security config, JWT filter e utils
├── entrypoint/              # Portas de entrada
│   └── rest/                # @RestController endpoints
└── knowledge/               # Domínio de conhecimento (feature module)
    ├── domain/              # KnowledgeDomain, KnowledgeCategory enums
    ├── ingest/              # Pipeline de ingestão (loader, parser, chunker)
    ├── retrieval/           # ContentRetriever, ContextBuilder
    └── prompt/              # PromptBuilder, system instructions
```

### Segurança (Backend)

- Autenticação stateless via JWT (JJWT library)
- BCrypt com strength 10 para hash de senhas
- Spring Security 6 com lambda DSL
- CSRF desabilitado (API REST stateless)
- CORS configurado para permitir o frontend React (porta 5173 em dev)
- Endpoints `/api/auth/**` são públicos
- Todos os demais endpoints requerem autenticação

---

## Frontend (React / TypeScript)

### Stack

- React 18+ com TypeScript
- Vite como bundler e dev server
- React Router para navegação
- TanStack Query para estado remoto (server state)
- React Hook Form + Zod para formulários e validação
- CSS Modules ou Tailwind CSS para estilização

### Estilo de Código

- Componentes funcionais com hooks (não usar class components)
- TypeScript strict mode habilitado
- Interfaces para props de componentes e respostas de API
- Custom hooks para lógica reutilizável (`useAuth`, `useChat`, `useKnowledge`)
- Separar lógica de UI dos componentes (hooks + use cases)
- Estado remoto gerenciado pelo TanStack Query — evitar estado global desnecessário
- Validações de formulário com Zod via `@hookform/resolvers`
- Componentes pequenos e reutilizáveis — máximo 300 linhas

### Estrutura de Diretórios (Frontend — Clean Architecture)

```
frontend/
├── public/
├── src/
│   ├── domain/              # Entidades e contratos de domínio
│   │   ├── entities/        # Interfaces TypeScript (User, Conversation, etc.)
│   │   └── contracts/       # Interfaces de repositórios
│   ├── application/         # Use Cases
│   │   └── <feature>/       # Ex: auth/, chat/, knowledge/, query/
│   ├── infrastructure/      # Clients HTTP, adaptadores de API
│   │   ├── http/            # HTTP client base com interceptors
│   │   └── repositories/   # Implementações dos contratos
│   ├── presentation/        # Pages, Components, Hooks
│   │   └── <feature>/
│   │       ├── pages/
│   │       ├── components/
│   │       └── hooks/       # TanStack Query hooks
│   ├── App.tsx
│   └── main.tsx
├── index.html
├── package.json
├── tsconfig.json
└── vite.config.ts
```

A camada de apresentação nunca acessa APIs diretamente — toda comunicação passa pelos use cases.

### Convenções React

- Nomes de componentes em PascalCase
- Nomes de hooks com prefixo `use`
- Nomes de arquivos de componentes em PascalCase (`ChatMessage.tsx`)
- Nomes de arquivos de hooks/utils em camelCase (`useAuth.ts`)
- Um componente por arquivo
- Props tipadas com interface dedicada
- Evitar `any` — usar tipos específicos

### API Client

- Centralizar HTTP client em `infrastructure/http/`
- Implementar contratos de `domain/contracts/` em `infrastructure/repositories/`
- Interceptar 401 para redirect ao login
- Token JWT armazenado em memória (variável) com refresh via localStorage
- Base URL configurável via variável de ambiente (`VITE_API_URL`)

---

## Convenções Gerais

- Commits em português, mensagens claras e descritivas
- Branches: `feature/`, `fix/`, `refactor/`
- Código em inglês (nomes de variáveis, classes, métodos)
- Documentação em português brasileiro
- Configurações externalizadas via variáveis de ambiente
