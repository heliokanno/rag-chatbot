# Estratégia de Testes

## Backend (Java / Spring Boot)

### Frameworks e Dependências

- JUnit 5 (via `spring-boot-starter-test`)
- Spring Security Test (`spring-security-test`)
- jqwik 1.9.x — testes baseados em propriedades (property-based testing)
- Testcontainers — PostgreSQL real para testes de integração
- MockMvc — testes de controller sem subir servidor completo

### Estrutura de Diretórios

```
backend/src/test/java/com/example/ragchatbot/
├── controller/     # Testes de controller com MockMvc
├── integration/    # Testes de integração com Testcontainers
├── knowledge/      # Testes do pipeline de conhecimento (ingestão, retrieval, context)
├── property/       # Testes de propriedade com jqwik
├── security/       # Testes de filtros e configuração de segurança
└── service/        # Testes unitários de services (mocks)
```

### Tipos de Teste (Backend)

#### Testes Unitários (service/)

- Mockar dependências externas (repositories, modelos LLM, embedding store)
- Focar na lógica de negócio e validações
- Nomear: `{Classe}Test.java`

#### Testes de Controller (controller/)

- Usar `@WebMvcTest(NomeController.class)`
- Mockar services com `@MockBean`
- Testar status codes, response bodies, validações de input
- Testar cenários autenticados e não-autenticados
- Nomear: `{Classe}Test.java`

#### Testes de Integração (integration/)

- Usar `@SpringBootTest` com Testcontainers para PostgreSQL
- Testar fluxos completos (controller → service → repository → banco)
- Configurar com perfil de teste ou propriedades in-line
- Nomear: `{Funcionalidade}IntegrationTest.java`

#### Testes de Propriedade (property/)

- Usar jqwik (`@Property`, `@ForAll`)
- Testar invariantes: validações de input, regras de negócio que devem valer para qualquer entrada
- Nomear: `{Funcionalidade}Properties.java`

#### Testes de Segurança (security/)

- Testar JWT filter (tokens válidos, expirados, malformados)
- Testar acesso a endpoints protegidos/públicos
- Testar isolamento entre usuários

#### Testes de Knowledge Pipeline (knowledge/)

- Testar ingestão com diferentes tipos de documento
- Testar chunking (tamanho, overlap, preservação de contexto)
- Testar metadata extraction
- Testar retrieval com filtros (domain, category)
- Testar ContextBuilder (formatação, source attribution)
- Testar PromptBuilder (estrutura do prompt)
- Nomear: `{Componente}Test.java`

### Convenções (Backend)

- Usar `@DisplayName` para descrever o cenário em português
- Padrão AAA (Arrange-Act-Assert) ou Given-When-Then
- Um assert lógico por teste (múltiplos asserts sobre o mesmo resultado são OK)
- Não testar código de framework (JPA, Spring Security internals)
- Testar edge cases: null, vazio, limites de tamanho, caracteres especiais

### Execução (Backend)

```bash
# Todos os testes
cd backend && ./mvnw test

# Apenas testes unitários (excluir integration)
cd backend && ./mvnw test -Dtest="!*IntegrationTest"

# Apenas um teste específico
cd backend && ./mvnw test -Dtest="ChatControllerTest"

# Testes com output detalhado
cd backend && ./mvnw test -Dsurefire.useFile=false
```

### Testcontainers

- Imagem: `pgvector/pgvector:pg16` (mesma do docker-compose para consistência)
- Flyway executa as migrações automaticamente no banco de teste
- Não depender de Docker Compose para rodar testes — Testcontainers gerencia o ciclo de vida

### Mocking de LLM

- Em testes unitários, mockar `ChatLanguageModel` e `EmbeddingModel`
- Em testes de integração que não precisam do LLM real, usar mock ou stub
- Não chamar Ollama em testes automatizados (lento e não determinístico)

---

## Frontend (React / TypeScript)

### Frameworks e Dependências

- Vitest — test runner (compatível com Vite)
- React Testing Library — testes de componentes
- MSW (Mock Service Worker) — mock de API requests
- Playwright ou Cypress — testes E2E (opcional, fase posterior)

### Estrutura de Diretórios

```
frontend/src/
├── components/
│   └── __tests__/      # Testes de componentes
├── hooks/
│   └── __tests__/      # Testes de custom hooks
├── services/
│   └── __tests__/      # Testes de API clients
└── test/
    ├── mocks/          # Handlers MSW
    └── setup.ts        # Setup global (MSW, cleanup)
```

### Tipos de Teste (Frontend)

#### Testes de Componente

- Renderizar componente isolado com React Testing Library
- Testar interação do usuário (click, input, submit)
- Testar estados visuais (loading, error, empty, success)
- Nomear: `{Componente}.test.tsx`

#### Testes de Hook

- Usar `renderHook` do React Testing Library
- Testar lógica de estado e side effects
- Mockar dependências (API, localStorage)
- Nomear: `{hook}.test.ts`

#### Testes de Service/API

- Usar MSW para interceptar requests HTTP
- Testar cenários de sucesso e erro
- Testar headers (Authorization), retry logic
- Nomear: `{service}.test.ts`

### Convenções (Frontend)

- Testar comportamento do usuário, não implementação interna
- Usar queries acessíveis (`getByRole`, `getByLabelText`) em vez de `getByTestId`
- Evitar testar estilos ou classes CSS
- Um arquivo de teste por componente/hook/service

### Execução (Frontend)

```bash
# Todos os testes
cd frontend && npm test

# Watch mode (desenvolvimento)
cd frontend && npm run test:watch

# Coverage
cd frontend && npm run test:coverage
```

---

## RAG Evaluation (Futuro)

Preparar estrutura para avaliação de qualidade do RAG:

- **Relevance** — os documentos recuperados são relevantes para a pergunta?
- **Faithfulness** — a resposta é fiel ao contexto recuperado?
- **Context Precision** — os chunks mais relevantes estão no topo?
- **Context Recall** — o contexto cobre toda a informação necessária?

Não implementar agora, mas manter a arquitetura pronta para adicionar métricas de avaliação.
