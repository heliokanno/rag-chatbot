# Design: Frontend Knowledge Platform

## Overview

Implementação das páginas Chat, Knowledge e Query seguindo Clean Architecture. A presentation layer usa TanStack Query para estado remoto e React Hook Form + Zod para formulários. Exibe source attribution, confidence levels e filtros por domain/category.

Pré-requisito: `frontend/001-project-setup` concluído.

## Novos Arquivos (Clean Architecture)

```
frontend/src/
├── domain/
│   ├── entities/
│   │   ├── Conversation.ts           # Interface Conversation, Message
│   │   ├── KnowledgeDocument.ts      # Interface KnowledgeDocument
│   │   └── QueryResponse.ts          # Interface QueryResponse, SourceInfo, ConfidenceLevel
│   └── contracts/
│       ├── ChatRepository.ts         # Interface ChatRepository
│       ├── KnowledgeRepository.ts    # Interface KnowledgeRepository
│       └── QueryRepository.ts        # Interface QueryRepository
├── application/
│   ├── chat/
│   │   ├── SendMessageUseCase.ts
│   │   ├── ListConversationsUseCase.ts
│   │   └── DeleteConversationUseCase.ts
│   ├── knowledge/
│   │   ├── IngestDocumentUseCase.ts
│   │   └── ListDocumentsUseCase.ts
│   └── query/
│       ├── RagQueryUseCase.ts
│       ├── ProjectQueryUseCase.ts
│       └── DeveloperQueryUseCase.ts
├── infrastructure/
│   └── repositories/
│       ├── ChatRepositoryImpl.ts      # POST /api/chat, GET/DELETE /api/conversations
│       ├── KnowledgeRepositoryImpl.ts # POST /api/knowledge/ingest
│       └── QueryRepositoryImpl.ts     # POST /api/rag/query, /api/project/query, /api/developer/query
└── presentation/
    ├── chat/
    │   ├── pages/
    │   │   └── ChatPage.tsx
    │   ├── components/
    │   │   ├── ChatMessage.tsx         # Bolha de mensagem (user/AI)
    │   │   ├── ChatInput.tsx           # Input com React Hook Form + Zod
    │   │   ├── ChatHistory.tsx         # Lista de mensagens
    │   │   └── ConversationList.tsx    # Sidebar com conversas (TanStack Query)
    │   └── hooks/
    │       └── useChat.ts             # TanStack Query hooks: queries + mutations
    ├── knowledge/
    │   ├── pages/
    │   │   └── KnowledgePage.tsx
    │   ├── components/
    │   │   ├── UploadForm.tsx          # React Hook Form + Zod com metadata
    │   │   ├── DocumentList.tsx        # TanStack Query table
    │   │   └── DomainFilter.tsx        # Filtros domain/category
    │   └── hooks/
    │       └── useKnowledge.ts        # TanStack Query hooks
    └── query/
        ├── pages/
        │   └── QueryPage.tsx
        ├── components/
        │   ├── QueryForm.tsx           # React Hook Form + Zod + filtros
        │   ├── ResponseDisplay.tsx     # Resposta com confidence badge
        │   └── SourceList.tsx          # Lista de sources com similarity
        └── hooks/
            └── useQuery.ts            # TanStack Query mutation
```

## Domain Entities

```typescript
// domain/entities/Conversation.ts
export interface Message {
  id: string;
  role: 'USER' | 'ASSISTANT';
  content: string;
  createdAt: string;
}

export interface Conversation {
  id: string;
  createdAt: string;
  lastMessageAt: string;
}

// domain/entities/KnowledgeDocument.ts
export interface KnowledgeDocument {
  id: string;
  filename: string;
  domain: string;
  category: string;
  sourceType: string;
  segmentCount: number;
  project?: string;
  createdAt: string;
}

// domain/entities/QueryResponse.ts
export type ConfidenceLevel = 'KNOWN' | 'INFERENCE' | 'SUGGESTION' | 'UNKNOWN';

export interface SourceInfo {
  fileName: string;
  domain: string;
  category: string;
  sourceType: string;
  filePath?: string;
  similarity: number;
}

export interface QueryResponse {
  answer: string;
  confidenceLevel: ConfidenceLevel;
  sources: SourceInfo[];
}
```

## Domain Contracts

```typescript
// domain/contracts/ChatRepository.ts
export interface ChatRepository {
  sendMessage(conversationId: string | null, message: string): Promise<ChatResponse>;
  listConversations(): Promise<Conversation[]>;
  getConversation(id: string): Promise<Message[]>;
  deleteConversation(id: string): Promise<void>;
}

// domain/contracts/KnowledgeRepository.ts
export interface KnowledgeRepository {
  ingestDocument(file: File, metadata: IngestMetadata): Promise<IngestResponse>;
  listDocuments(filters?: DocumentFilters): Promise<KnowledgeDocument[]>;
}

// domain/contracts/QueryRepository.ts
export interface QueryRepository {
  ragQuery(request: QueryRequest): Promise<QueryResponse>;
  projectQuery(request: QueryRequest): Promise<QueryResponse>;
  developerQuery(request: QueryRequest): Promise<QueryResponse>;
}
```

## TanStack Query Hooks (Presentation Layer)

```typescript
// presentation/chat/hooks/useChat.ts
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';

export function useConversations() {
  return useQuery({
    queryKey: ['conversations'],
    queryFn: () => listConversationsUseCase.execute(),
  });
}

export function useSendMessage() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (params: { conversationId: string | null; message: string }) =>
      sendMessageUseCase.execute(params.conversationId, params.message),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['conversations'] });
    },
  });
}
```

## Zod Validation Schemas

```typescript
// presentation/knowledge/components/UploadForm.tsx
const uploadSchema = z.object({
  domain: z.enum(['PROJECT', 'DEVELOPMENT']),
  category: z.string().min(1),
  sourceType: z.string().min(1),
  project: z.string().optional(),
  version: z.string().optional(),
  language: z.string().optional(),
});

// presentation/query/components/QueryForm.tsx
const querySchema = z.object({
  question: z.string().min(1, 'Pergunta obrigatória'),
  domains: z.array(z.string()).optional(),
  categories: z.array(z.string()).optional(),
  topK: z.number().min(1).max(20).optional(),
});
```

## Confidence Level Badges

```typescript
const confidenceBadge = {
  KNOWN:      { label: 'Known',      color: 'green'  },
  INFERENCE:  { label: 'Inference',  color: 'blue'   },
  SUGGESTION: { label: 'Suggestion', color: 'yellow' },
  UNKNOWN:    { label: 'Unknown',    color: 'gray'   },
};
```

## Category Options (dinâmicas por domain)

```typescript
const categoriesByDomain = {
  PROJECT: ['REQUIREMENTS', 'BUSINESS_RULES', 'USE_CASES', 'DOMAIN', 'FEATURES', 'WORKFLOWS', 'INTEGRATIONS', 'API', 'DATA_MODEL'],
  DEVELOPMENT: ['ARCHITECTURE', 'SPECIFICATIONS', 'TECHNICAL_DECISIONS', 'SOURCE_CODE', 'DATABASE', 'MIGRATIONS', 'API', 'TESTS', 'INFRASTRUCTURE', 'CI_CD', 'DOCUMENTATION', 'GUIDELINES', 'CONFIGURATION'],
};
```

## Rotas Atualizadas

```typescript
<QueryClientProvider client={queryClient}>
  <Routes>
    <Route path="/" element={<LoginPage />} />
    <Route element={<ProtectedRoute />}>
      <Route element={<Layout />}>
        <Route path="/chat" element={<ChatPage />} />
        <Route path="/knowledge" element={<KnowledgePage />} />
        <Route path="/query" element={<QueryPage />} />
      </Route>
    </Route>
  </Routes>
</QueryClientProvider>
```
