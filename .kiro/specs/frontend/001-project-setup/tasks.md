# Tasks: Frontend Project Setup

Pré-requisito: diretório `frontend/` criado na raiz do monorepo.

## Tasks

- [ ] 1. Inicializar projeto
  - [ ] 1.1 Criar projeto React com Vite + TypeScript (`npm create vite@latest frontend -- --template react-ts`)
  - [ ] 1.2 Configurar vite.config.ts com proxy `/api` → `http://localhost:8080`
  - [ ] 1.3 Configurar tsconfig.json com strict mode
  - [ ] 1.4 Instalar e configurar ESLint + Prettier
  - _Requirements: 1.1, 1.2, 1.3, 1.4, 3.2, 3.3_

- [ ] 2. Estrutura de diretórios
  - [ ] 2.1 Criar diretórios: components/, pages/, hooks/, services/, types/, contexts/, utils/
  - [ ] 2.2 Criar componentes base: Button, Input, Loading
  - _Requirements: 3.1_

- [ ] 3. API Client
  - [ ] 3.1 Criar `services/api.ts` com fetch wrapper + interceptors
  - [ ] 3.2 Criar `utils/token.ts` (getToken, setToken, removeToken)
  - [ ] 3.3 Criar `types/auth.ts` (interfaces)
  - [ ] 3.4 Criar `services/authService.ts` (login, register)
  - _Requirements: 2.1, 2.2, 2.3, 6.1, 6.2, 6.3_

- [ ] 4. Autenticação
  - [ ] 4.1 Criar `contexts/AuthContext.tsx` (provider + hook)
  - [ ] 4.2 Criar `pages/LoginPage.tsx` (login + register forms)
  - [ ] 4.3 Implementar validação client-side
  - [ ] 4.4 Implementar redirect após login/401
  - _Requirements: 4.1, 4.2, 4.3, 4.4, 4.5, 4.6, 4.7_

- [ ] 5. Layout e Navegação
  - [ ] 5.1 Instalar react-router-dom
  - [ ] 5.2 Criar `components/Layout/Layout.tsx` (header + sidebar + content area)
  - [ ] 5.3 Criar ProtectedRoute component
  - [ ] 5.4 Configurar rotas em App.tsx
  - [ ] 5.5 Criar `pages/HomePage.tsx` (placeholder)
  - [ ] 5.6 Tornar layout responsivo (sidebar colapsável < 768px)
  - _Requirements: 5.1, 5.2, 5.3, 5.4, 5.5_

- [ ] 6. Testes
  - [ ] 6.1 Instalar e configurar Vitest + React Testing Library + jsdom
  - [ ] 6.2 Criar teste smoke: App renderiza sem erro
  - [ ] 6.3 Verificar `npm test` funciona
  - _Requirements: 7.1, 7.2, 7.3, 7.4_
