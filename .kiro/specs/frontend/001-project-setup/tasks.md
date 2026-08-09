# Tasks: Frontend Project Setup

Pré-requisito: diretório `frontend/` criado na raiz do monorepo.

## Tasks

- [ ] 1. Inicializar projeto
  - [ ] 1.1 Criar projeto React com Vite + TypeScript (`npm create vite@latest frontend -- --template react-ts`)
  - [ ] 1.2 Configurar vite.config.ts com proxy `/api` → `http://localhost:8080`
  - [ ] 1.3 Configurar tsconfig.json com strict mode
  - [ ] 1.4 Instalar e configurar ESLint + Prettier
  - [ ] 1.5 Instalar dependências core: `@tanstack/react-query`, `react-hook-form`, `@hookform/resolvers`, `zod`, `react-router-dom`
  - _Requirements: Projeto React com Vite, Proxy para Backend, Dependências Core_

- [ ] 2. Estrutura Clean Architecture
  - [ ] 2.1 Criar diretórios: `src/domain/entities/`, `src/domain/contracts/`
  - [ ] 2.2 Criar diretórios: `src/application/auth/`
  - [ ] 2.3 Criar diretórios: `src/infrastructure/http/`, `src/infrastructure/repositories/`
  - [ ] 2.4 Criar diretórios: `src/presentation/auth/{pages,components,hooks}/`, `src/presentation/shared/{components,hooks}/`, `src/presentation/home/pages/`
  - _Requirements: Estrutura Clean Architecture_

- [ ] 3. Domain e Infrastructure
  - [ ] 3.1 Criar `domain/entities/User.ts` (interface User)
  - [ ] 3.2 Criar `domain/contracts/AuthRepository.ts` (interface)
  - [ ] 3.3 Criar `infrastructure/http/httpClient.ts` (fetch wrapper + interceptors JWT/401)
  - [ ] 3.4 Criar `infrastructure/repositories/AuthRepositoryImpl.ts`
  - _Requirements: API Client (Infrastructure Layer), Estrutura Clean Architecture_

- [ ] 4. Application (Use Cases)
  - [ ] 4.1 Criar `application/auth/LoginUseCase.ts`
  - [ ] 4.2 Criar `application/auth/RegisterUseCase.ts`
  - _Requirements: Estrutura Clean Architecture_

- [ ] 5. Autenticação (Presentation)
  - [ ] 5.1 Criar `presentation/auth/hooks/useAuth.ts` com TanStack Query mutations
  - [ ] 5.2 Criar `presentation/auth/components/LoginForm.tsx` com React Hook Form + Zod
  - [ ] 5.3 Criar `presentation/auth/components/RegisterForm.tsx` com React Hook Form + Zod
  - [ ] 5.4 Criar `presentation/auth/pages/LoginPage.tsx`
  - [ ] 5.5 Implementar redirect após login/401
  - _Requirements: Autenticação, Dependências Core_

- [ ] 6. Layout e Navegação
  - [ ] 6.1 Criar `presentation/shared/components/Layout.tsx` (header + sidebar + content)
  - [ ] 6.2 Criar `presentation/shared/components/Header.tsx`
  - [ ] 6.3 Criar `presentation/shared/components/Sidebar.tsx` (colapsável < 768px)
  - [ ] 6.4 Criar `presentation/shared/hooks/useProtectedRoute.ts`
  - [ ] 6.5 Configurar rotas em App.tsx com QueryClientProvider + React Router
  - [ ] 6.6 Criar `presentation/home/pages/HomePage.tsx` (placeholder)
  - _Requirements: Layout e Navegação_

- [ ] 7. Testes
  - [ ] 7.1 Instalar e configurar Vitest + React Testing Library + jsdom
  - [ ] 7.2 Criar teste smoke: App renderiza sem erro
  - [ ] 7.3 Verificar `npm test` funciona
  - _Requirements: Testes_
