# Tasks: Frontend Knowledge Platform

Pré-requisito: `frontend/001-project-setup` concluído.

## Tasks

- [ ] 1. Domain Layer
  - [ ] 1.1 Criar `domain/entities/Conversation.ts` (Conversation, Message)
  - [ ] 1.2 Criar `domain/entities/KnowledgeDocument.ts`
  - [ ] 1.3 Criar `domain/entities/QueryResponse.ts` (QueryResponse, SourceInfo, ConfidenceLevel)
  - [ ] 1.4 Criar `domain/contracts/ChatRepository.ts`
  - [ ] 1.5 Criar `domain/contracts/KnowledgeRepository.ts`
  - [ ] 1.6 Criar `domain/contracts/QueryRepository.ts`
  - _Requirements: API Integration (Infrastructure Layer)_

- [ ] 2. Application Layer (Use Cases)
  - [ ] 2.1 Criar `application/chat/SendMessageUseCase.ts`
  - [ ] 2.2 Criar `application/chat/ListConversationsUseCase.ts`
  - [ ] 2.3 Criar `application/chat/DeleteConversationUseCase.ts`
  - [ ] 2.4 Criar `application/knowledge/IngestDocumentUseCase.ts`
  - [ ] 2.5 Criar `application/knowledge/ListDocumentsUseCase.ts`
  - [ ] 2.6 Criar `application/query/RagQueryUseCase.ts`
  - [ ] 2.7 Criar `application/query/ProjectQueryUseCase.ts`
  - [ ] 2.8 Criar `application/query/DeveloperQueryUseCase.ts`
  - _Requirements: API Integration (Infrastructure Layer)_

- [ ] 3. Infrastructure Layer (Repositories)
  - [ ] 3.1 Criar `infrastructure/repositories/ChatRepositoryImpl.ts`
  - [ ] 3.2 Criar `infrastructure/repositories/KnowledgeRepositoryImpl.ts`
  - [ ] 3.3 Criar `infrastructure/repositories/QueryRepositoryImpl.ts`
  - _Requirements: API Integration (Infrastructure Layer)_

- [ ] 4. Chat Feature (Presentation)
  - [ ] 4.1 Criar `presentation/chat/hooks/useChat.ts` (TanStack Query hooks)
  - [ ] 4.2 Criar `presentation/chat/components/ChatMessage.tsx`
  - [ ] 4.3 Criar `presentation/chat/components/ChatInput.tsx` (React Hook Form + Zod)
  - [ ] 4.4 Criar `presentation/chat/components/ChatHistory.tsx`
  - [ ] 4.5 Criar `presentation/chat/components/ConversationList.tsx`
  - [ ] 4.6 Criar `presentation/chat/pages/ChatPage.tsx`
  - _Requirements: Chat Page_

- [ ] 5. Knowledge Feature (Presentation)
  - [ ] 5.1 Criar `presentation/knowledge/hooks/useKnowledge.ts` (TanStack Query hooks)
  - [ ] 5.2 Criar `presentation/knowledge/components/UploadForm.tsx` (React Hook Form + Zod)
  - [ ] 5.3 Criar `presentation/knowledge/components/DocumentList.tsx`
  - [ ] 5.4 Criar `presentation/knowledge/components/DomainFilter.tsx`
  - [ ] 5.5 Criar `presentation/knowledge/pages/KnowledgePage.tsx`
  - _Requirements: Knowledge Management Page_

- [ ] 6. Query Feature (Presentation)
  - [ ] 6.1 Criar `presentation/query/hooks/useQuery.ts` (TanStack Query mutation)
  - [ ] 6.2 Criar `presentation/query/components/QueryForm.tsx` (React Hook Form + Zod)
  - [ ] 6.3 Criar `presentation/query/components/ResponseDisplay.tsx` (confidence badges)
  - [ ] 6.4 Criar `presentation/query/components/SourceList.tsx`
  - [ ] 6.5 Criar `presentation/query/pages/QueryPage.tsx`
  - _Requirements: Query Page_

- [ ] 7. Navegação e Layout
  - [ ] 7.1 Atualizar Sidebar com links: Chat, Knowledge, Query
  - [ ] 7.2 Atualizar rotas em App.tsx
  - [ ] 7.3 Garantir responsividade em todas as páginas
  - _Requirements: Navigation, Responsividade_

- [ ] 8. Testes
  - [ ] 8.1 Instalar e configurar MSW
  - [ ] 8.2 Testes de componente: ChatInput, UploadForm, QueryForm, SourceList
  - [ ] 8.3 Testes de hook: useChat, useKnowledge, useQuery
  - _Requirements: Testes_
