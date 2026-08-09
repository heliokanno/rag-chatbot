# Requirements: Frontend Project Setup

## Introduction

Setup inicial do frontend React com TypeScript e Vite no diretório `frontend/`. Segue Clean Architecture com camadas domain/application/infrastructure/presentation. Inclui configuração de TanStack Query, React Hook Form + Zod, autenticação básica (login/register) e layout base da aplicação.

---

## Requirements

### Projeto React com Vite

WHEN creating the frontend application
THE SYSTEM SHALL use React 18+ with TypeScript and Vite as bundler

WHEN organizing the frontend in the monorepo
THE SYSTEM SHALL place all files inside `frontend/`

WHEN a developer runs `npm install && npm run dev`
THE SYSTEM SHALL start the dev server on port 5173

WHEN a developer runs `npm run build`
THE SYSTEM SHALL generate a production build in `frontend/dist/`

### Proxy para Backend

WHEN the dev server receives requests to `/api/*`
THE SYSTEM SHALL proxy them to `http://localhost:8080`

WHEN configuring the API base URL
THE SYSTEM SHALL read from `VITE_API_URL` environment variable

WHEN running in production
THE SYSTEM SHALL communicate with the API via the configured URL

### Estrutura Clean Architecture

WHEN organizing the frontend source code
THE SYSTEM SHALL follow Clean Architecture with layers: domain/, application/, infrastructure/, presentation/

WHEN defining domain entities and contracts
THE SYSTEM SHALL place them in `src/domain/`

WHEN implementing use cases
THE SYSTEM SHALL place them in `src/application/`

WHEN implementing HTTP clients and API adapters
THE SYSTEM SHALL place them in `src/infrastructure/`

WHEN implementing pages, components, and hooks
THE SYSTEM SHALL place them in `src/presentation/<feature>/`

WHEN the presentation layer needs data from APIs
THE SYSTEM SHALL access it through use cases only (never directly calling infrastructure)

WHEN configuring code quality tools
THE SYSTEM SHALL include ESLint and Prettier

WHEN configuring TypeScript
THE SYSTEM SHALL enable strict mode

### Dependências Core

WHEN managing remote server state
THE SYSTEM SHALL use TanStack Query

WHEN handling forms
THE SYSTEM SHALL use React Hook Form with Zod for validation

WHEN navigating between pages
THE SYSTEM SHALL use React Router

### Autenticação

WHEN a user accesses the login page
THE SYSTEM SHALL display fields for username and password

WHEN a user accesses the registration section
THE SYSTEM SHALL display fields for username and password

WHEN validating user input on the client
THE SYSTEM SHALL use Zod schemas enforcing username 3-50 chars and password ≥ 8 chars

WHEN login or registration succeeds
THE SYSTEM SHALL redirect to the main page

WHEN storing the JWT token
THE SYSTEM SHALL use AuthContext (in memory + localStorage for persistence)

WHEN making authenticated requests
THE SYSTEM SHALL include header `Authorization: Bearer <token>`

WHEN receiving a 401 response
THE SYSTEM SHALL redirect to the login page

### Layout e Navegação

WHEN displaying the application
THE SYSTEM SHALL show a base layout with header and sidebar/menu

WHEN navigating between pages
THE SYSTEM SHALL use React Router

WHEN a non-authenticated user tries to access protected routes
THE SYSTEM SHALL redirect to login

WHEN rendering on viewports from 320px to 1920px
THE SYSTEM SHALL display a responsive layout

WHEN the viewport is smaller than 768px
THE SYSTEM SHALL collapse the sidebar

### API Client (Infrastructure Layer)

WHEN making HTTP requests to the backend
THE SYSTEM SHALL use an HTTP client in `src/infrastructure/` with interceptors for JWT token, 401 handling, and network errors

WHEN managing remote state in the presentation layer
THE SYSTEM SHALL use TanStack Query hooks wrapping the infrastructure clients

WHEN typing API responses
THE SYSTEM SHALL use TypeScript interfaces defined in `src/domain/`

### Testes

WHEN configuring the test runner
THE SYSTEM SHALL use Vitest

WHEN configuring component testing
THE SYSTEM SHALL use React Testing Library

WHEN running the test suite
THE SYSTEM SHALL include at least 1 smoke test (App renders without error)

WHEN a developer runs `npm test`
THE SYSTEM SHALL execute all tests
