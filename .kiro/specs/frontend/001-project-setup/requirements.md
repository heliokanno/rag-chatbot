# Requirements: Frontend Project Setup

## Introduction

Setup inicial do frontend React com TypeScript e Vite no diretório `frontend/`. Inclui estrutura de diretórios, configuração de proxy para o backend, autenticação básica (login/register) e layout base da aplicação.

---

## Requirements

### Requirement 1: Projeto React com Vite

1. O frontend DEVE ser uma aplicação React 18+ com TypeScript.
2. Bundler: Vite.
3. Diretório: `frontend/` na raiz do monorepo.
4. `npm install && npm run dev` DEVE iniciar o dev server na porta 5173.
5. `npm run build` DEVE gerar build de produção em `frontend/dist/`.

### Requirement 2: Proxy para Backend

1. O Vite DEVE fazer proxy de `/api/*` para `http://localhost:8080`.
2. A base URL da API DEVE ser configurável via `VITE_API_URL`.
3. Em produção, o frontend DEVE comunicar-se com a API via URL configurada.

### Requirement 3: Estrutura de Diretórios

1. O projeto DEVE seguir a estrutura:
   ```
   frontend/src/
   ├── components/      # Componentes reutilizáveis
   ├── pages/           # Páginas/rotas
   ├── hooks/           # Custom hooks
   ├── services/        # API clients
   ├── types/           # Interfaces TypeScript
   ├── contexts/        # React Contexts
   ├── utils/           # Funções utilitárias
   ├── App.tsx
   └── main.tsx
   ```
2. Configuração de linting (ESLint) e formatação (Prettier) incluída.
3. TypeScript strict mode habilitado.

### Requirement 4: Autenticação

1. DEVE existir uma página de Login com campos username e password.
2. DEVE existir uma página/seção de Registro com campos username e password.
3. Validação client-side: username 3-50 chars, password ≥ 8 chars.
4. Após login/registro com sucesso, redirecionar para página principal.
5. Token JWT armazenado via AuthContext (em memória + localStorage para persistência).
6. Todas as requests autenticadas DEVEM incluir header `Authorization: Bearer <token>`.
7. Ao receber 401, redirecionar para login.

### Requirement 5: Layout e Navegação

1. DEVE existir um layout base com header e sidebar/menu.
2. React Router para navegação entre páginas.
3. Rotas protegidas (requerem autenticação) vs rotas públicas (login/register).
4. Layout responsivo (320px a 1920px).
5. Sidebar colapsável em viewports menores que 768px.

### Requirement 6: API Client

1. Criar service base (`services/api.ts`) com interceptors para:
   - Adicionar token JWT automaticamente.
   - Tratar 401 → redirect login.
   - Tratar erros de rede.
2. Usar fetch API ou Axios.
3. Tipagem completa das responses com interfaces TypeScript.

### Requirement 7: Testes

1. Configurar Vitest como test runner.
2. Configurar React Testing Library.
3. Ao menos 1 teste de smoke (App renderiza sem erro).
4. `npm test` DEVE executar os testes.
