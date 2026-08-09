# Design: Frontend Knowledge Platform

## Overview

Implementação das páginas Chat, Knowledge e Query que consomem a API do backend (002-knowledge-platform). Exibe source attribution, confidence levels e filtros por domain/category.

Pré-requisito: `frontend/001-project-setup` concluído.

## Novos Arquivos

```
frontend/src/
├── components/
│   ├── Chat/
│   │   ├── ChatMessage.tsx         # Bolha de mensagem (user/AI)
│   │   ├── ChatInput.tsx           # Input + botão enviar
│   │   ├── ChatHistory.tsx         # Lista de mensagens
│   │   └── ConversationList.tsx    # Sidebar com conversas
│   ├── Knowledge/
│   │   ├── UploadForm.tsx          # Form de upload com metadata
│   │   ├── DocumentList.tsx        # Tabela de documentos
│   │   └── DomainFilter.tsx        # Filtros domain/category
│   └── Query/
│       ├── QueryForm.tsx           # Input + filtros + tipo de query
│       ├── ResponseDisplay.tsx     # Resposta com confidence badge
│       └── SourceList.tsx          # Lista de sources com similarity
├── pages/
│   ├── ChatPage.tsx
│   ├── KnowledgePage.tsx
│   └── QueryPage.tsx
├── hooks/
│   ├── useChat.ts                  # Estado: messages, conversations, send, delete
│   ├── useKnowledge.ts             # Estado: documents, upload, filter
│   └── useQuery.ts                 # Estado: response, sources, loading
├── services/
│   ├── chatService.ts              # POST /api/chat, GET/DELETE /api/conversations
│   ├── knowledgeService.ts         # POST /api/knowledge/ingest
│   └── queryService.ts             # POST /api/rag/query, /api/project/query, /api/developer/query
└── types/
    ├── chat.ts                     # ChatRequest, ChatResponse, Conversation, Message
    ├── knowledge.ts                # IngestRequest, IngestResponse, KnowledgeDocument
    └── query.ts                    # QueryRequest, QueryResponse, SourceInfo, ConfidenceLevel
```

## Types

```typescript
// types/query.ts
interface QueryRequest {
  question: string;
  domains?: string[];
  categories?: string[];
  topK?: number;
}

interface QueryResponse {
  answer: string;
  confidenceLevel: 'KNOWN' | 'INFERENCE' | 'SUGGESTION' | 'UNKNOWN';
  sources: SourceInfo[];
}

interface SourceInfo {
  fileName: string;
  domain: string;
  category: string;
  sourceType: string;
  filePath?: string;
  similarity: number;
}

// types/knowledge.ts
interface KnowledgeDocument {
  id: string;
  filename: string;
  domain: string;
  category: string;
  sourceType: string;
  segmentCount: number;
  project?: string;
  createdAt: string;
}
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
```
