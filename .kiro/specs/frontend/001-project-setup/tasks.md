# Tasks: Frontend Project Setup

Pré-requisito: diretório `frontend/` criado na raiz do monorepo.

## Tasks

- [x] 1. Inicializar projeto
  - [x] 1.1 Criar projeto React com Vite + TypeScript (`npm create vite@latest frontend -- --template react-ts`)
  - [x] 1.2 Configurar vite.config.ts com proxy `/api` → `http://localhost:8080`
  - [x] 1.3 Configurar tsconfig.json com strict mode
  - [x] 1.4 Instalar e configurar ESLint + Prettier
  - [x] 1.5 Instalar dependências core: `@tanstack/react-query`, `react-hook-form`, `@hookform/resolvers`, `zod`, `react-router-dom`
  - _Requirements: Projeto React com Vite, Proxy para Backend, Dependências Core_

- [x] 2. Estrutura Clean Architecture
  - [x] 2.1 Criar diretórios: `src/domain/entities/`, `src/domain/contracts/`
  - [x] 2.2 Criar diretórios: `src/application/auth/`
  - [x] 2.3 Criar diretórios: `src/infrastructure/http/`, `src/infrastructure/repositories/`
  - [x] 2.4 Criar diretórios: `src/presentation/auth/{pages,components,hooks}/`, `src/presentation/shared/{components,hooks}/`, `src/presentation/home/pages/`
  - _Requirements: Estrutura Clean Architecture_

- [x] 3. Domain e Infrastructure
  - [x] 3.1 Criar `domain/entities/User.ts` (interface User)
  - [x] 3.2 Criar `domain/contracts/AuthRepository.ts` (interface)
  - [x] 3.3 Criar `infrastructure/http/httpClient.ts` (fetch wrapper + interceptors JWT/401)
  - [x] 3.4 Criar `infrastructure/repositories/AuthRepositoryImpl.ts`
  - _Requirements: API Client (Infrastructure Layer), Estrutura Clean Architecture_

- [x] 4. Application (Use Cases)
  - [x] 4.1 Criar `application/auth/LoginUseCase.ts`
  - [x] 4.2 Criar `application/auth/RegisterUseCase.ts`
  - _Requirements: Estrutura Clean Architecture_

- [x] 5. Autenticação (Presentation)
  - [x] 5.1 Criar `presentation/auth/hooks/useAuth.ts` com TanStack Query mutations
  - [x] 5.2 Criar `presentation/auth/components/LoginForm.tsx` com React Hook Form + Zod
  - [x] 5.3 Criar `presentation/auth/components/RegisterForm.tsx` com React Hook Form + Zod
  - [x] 5.4 Criar `presentation/auth/pages/LoginPage.tsx`
  - [x] 5.5 Implementar redirect após login/401
  - _Requirements: Autenticação, Dependências Core_

- [x] 6. Layout e Navegação
  - [x] 6.1 Criar `presentation/shared/components/Layout.tsx` (header + sidebar + content)
  - [x] 6.2 Criar `presentation/shared/components/Header.tsx`
  - [x] 6.3 Criar `presentation/shared/components/Sidebar.tsx` (colapsável < 768px)
  - [x] 6.4 Criar `presentation/shared/hooks/useProtectedRoute.ts`
  - [x] 6.5 Configurar rotas em App.tsx com QueryClientProvider + React Router
  - [x] 6.6 Criar `presentation/home/pages/HomePage.tsx` (placeholder)
  - _Requirements: Layout e Navegação_

- [x] 7. Testes
  - [x] 7.1 Instalar e configurar Vitest + React Testing Library + jsdom
  - [x] 7.2 Criar teste smoke: App renderiza sem erro
  - [x] 7.3 Verificar `npm test` funciona
  - _Requirements: Testes_
