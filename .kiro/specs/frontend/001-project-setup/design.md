# Design: Frontend Project Setup

## Overview

Criação do projeto React com TypeScript e Vite seguindo Clean Architecture. Setup mínimo funcional: autenticação, layout, navegação, TanStack Query e API client. Sem funcionalidades de Knowledge Platform (essas ficam na `002`).

## Stack

- React 18+
- TypeScript (strict mode)
- Vite 5+
- React Router 6+
- TanStack Query
- React Hook Form + Zod
- Vitest + React Testing Library
- ESLint + Prettier

## Estrutura Clean Architecture

```
frontend/
├── public/
├── src/
│   ├── domain/                     # Entidades e contratos de domínio
│   │   ├── entities/
│   │   │   └── User.ts            # Interface User
│   │   └── contracts/
│   │       └── AuthRepository.ts  # Interface do repositório de auth
│   ├── application/                # Use Cases
│   │   └── auth/
│   │       ├── LoginUseCase.ts
│   │       └── RegisterUseCase.ts
│   ├── infrastructure/             # Clients HTTP, adaptadores de API
│   │   ├── http/
│   │   │   └── httpClient.ts      # Base HTTP client com interceptors
│   │   └── repositories/
│   │       └── AuthRepositoryImpl.ts  # Implementação do contrato
│   ├── presentation/               # Pages, Components, Hooks
│   │   ├── auth/
│   │   │   ├── pages/
│   │   │   │   └── LoginPage.tsx
│   │   │   ├── components/
│   │   │   │   ├── LoginForm.tsx
│   │   │   │   └── RegisterForm.tsx
│   │   │   └── hooks/
│   │   │       └── useAuth.ts
│   │   ├── shared/
│   │   │   ├── components/
│   │   │   │   ├── Layout.tsx
│   │   │   │   ├── Header.tsx
│   │   │   │   ├── Sidebar.tsx
│   │   │   │   ├── Button.tsx
│   │   │   │   ├── Input.tsx
│   │   │   │   └── Loading.tsx
│   │   │   └── hooks/
│   │   │       └── useProtectedRoute.ts
│   │   └── home/
│   │       └── pages/
│   │           └── HomePage.tsx    # Placeholder (será Chat na 002)
│   ├── App.tsx                     # Routes + Providers
│   └── main.tsx                    # Entry point
├── index.html
├── package.json
├── tsconfig.json
├── vite.config.ts
├── .eslintrc.cjs
├── .prettierrc
└── vitest.config.ts
```

## vite.config.ts

```typescript
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
});
```

## Domain Layer

```typescript
// domain/entities/User.ts
export interface User {
  username: string;
}

// domain/contracts/AuthRepository.ts
export interface AuthRepository {
  login(username: string, password: string): Promise<{ token: string; username: string }>;
  register(username: string, password: string): Promise<{ id: number; username: string }>;
}
```

## Application Layer (Use Cases)

```typescript
// application/auth/LoginUseCase.ts
export class LoginUseCase {
  constructor(private readonly authRepository: AuthRepository) {}

  async execute(username: string, password: string): Promise<{ token: string; username: string }> {
    return this.authRepository.login(username, password);
  }
}
```

## Infrastructure Layer

```typescript
// infrastructure/http/httpClient.ts
const httpClient = {
  async request<T>(endpoint: string, options?: RequestInit): Promise<T> {
    const token = getToken();
    const headers: HeadersInit = { 'Content-Type': 'application/json' };
    if (token) headers['Authorization'] = `Bearer ${token}`;

    const response = await fetch(endpoint, { ...options, headers });

    if (response.status === 401) {
      removeToken();
      window.location.href = '/';
      throw new Error('Unauthorized');
    }

    if (!response.ok) throw new Error(await response.text());
    return response.json();
  },
};
```

## Presentation Layer — Auth Hook com TanStack Query

```typescript
// presentation/auth/hooks/useAuth.ts
import { useMutation } from '@tanstack/react-query';

export function useLogin() {
  return useMutation({
    mutationFn: ({ username, password }: LoginFormData) =>
      loginUseCase.execute(username, password),
    onSuccess: (data) => {
      setToken(data.token);
      navigate('/home');
    },
  });
}
```

## Validação com Zod

```typescript
// presentation/auth/components/LoginForm.tsx
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';

const loginSchema = z.object({
  username: z.string().min(3).max(50),
  password: z.string().min(8),
});

type LoginFormData = z.infer<typeof loginSchema>;
```

## Rotas

```typescript
<QueryClientProvider client={queryClient}>
  <Routes>
    <Route path="/" element={<LoginPage />} />
    <Route element={<ProtectedRoute />}>
      <Route element={<Layout />}>
        <Route path="/home" element={<HomePage />} />
      </Route>
    </Route>
  </Routes>
</QueryClientProvider>
```
