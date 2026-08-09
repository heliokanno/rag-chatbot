# Design: Frontend Project Setup

## Overview

Criação do projeto React com TypeScript e Vite. Setup mínimo funcional: autenticação, layout, navegação e API client. Sem funcionalidades de Knowledge Platform (essas ficam na `002`).

## Stack

- React 18+
- TypeScript (strict mode)
- Vite 5+
- React Router 6+
- Vitest + React Testing Library
- ESLint + Prettier

## Estrutura

```
frontend/
├── public/
├── src/
│   ├── components/
│   │   ├── Layout/
│   │   │   ├── Layout.tsx          # Shell principal (header + sidebar + content)
│   │   │   ├── Header.tsx
│   │   │   └── Sidebar.tsx
│   │   └── Common/
│   │       ├── Button.tsx
│   │       ├── Input.tsx
│   │       └── Loading.tsx
│   ├── pages/
│   │   ├── LoginPage.tsx
│   │   └── HomePage.tsx            # Placeholder (será Chat na 002)
│   ├── hooks/
│   │   └── useAuth.ts
│   ├── services/
│   │   ├── api.ts                  # Base HTTP client
│   │   └── authService.ts          # login(), register()
│   ├── types/
│   │   └── auth.ts                 # LoginRequest, LoginResponse, etc.
│   ├── contexts/
│   │   └── AuthContext.tsx         # Provider + hook useAuth
│   ├── utils/
│   │   └── token.ts               # getToken, setToken, removeToken
│   ├── App.tsx                     # Routes + AuthProvider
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

## AuthContext

```typescript
interface AuthContextType {
  token: string | null;
  user: { username: string } | null;
  isAuthenticated: boolean;
  login: (username: string, password: string) => Promise<void>;
  register: (username: string, password: string) => Promise<void>;
  logout: () => void;
}
```

## API Client (services/api.ts)

```typescript
const api = {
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
  get: <T>(url: string) => api.request<T>(url),
  post: <T>(url: string, body: unknown) => api.request<T>(url, { method: 'POST', body: JSON.stringify(body) }),
};
```

## Rotas

```typescript
<Routes>
  <Route path="/" element={<LoginPage />} />
  <Route element={<ProtectedRoute />}>
    <Route path="/home" element={<Layout><HomePage /></Layout>} />
  </Route>
</Routes>
```
