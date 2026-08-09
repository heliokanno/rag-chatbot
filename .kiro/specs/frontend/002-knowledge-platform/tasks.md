# Tasks: Frontend Knowledge Platform

Pré-requisito: `frontend/001-project-setup` concluído.

## Tasks

- [ ] 1. Types e Services
  - [ ] 1.1 Criar `types/chat.ts`, `types/knowledge.ts`, `types/query.ts`
  - [ ] 1.2 Criar `services/chatService.ts`
  - [ ] 1.3 Criar `services/knowledgeService.ts`
  - [ ] 1.4 Criar `services/queryService.ts`
  - _Requirements: 6.1, 6.2, 6.3, 6.4_

- [ ] 2. Chat Page
  - [ ] 2.1 Criar `hooks/useChat.ts`
  - [ ] 2.2 Criar `components/Chat/ChatMessage.tsx`
  - [ ] 2.3 Criar `components/Chat/ChatInput.tsx`
  - [ ] 2.4 Criar `components/Chat/ChatHistory.tsx`
  - [ ] 2.5 Criar `components/Chat/ConversationList.tsx`
  - [ ] 2.6 Criar `pages/ChatPage.tsx`
  - _Requirements: 1.1, 1.2, 1.3, 1.4, 1.5, 1.6, 1.7, 1.8, 1.9_

- [ ] 3. Knowledge Page
  - [ ] 3.1 Criar `hooks/useKnowledge.ts`
  - [ ] 3.2 Criar `components/Knowledge/UploadForm.tsx`
  - [ ] 3.3 Criar `components/Knowledge/DocumentList.tsx`
  - [ ] 3.4 Criar `components/Knowledge/DomainFilter.tsx`
  - [ ] 3.5 Criar `pages/KnowledgePage.tsx`
  - _Requirements: 2.1, 2.2, 2.3, 2.4, 2.5, 2.6, 2.7_

- [ ] 4. Query Page
  - [ ] 4.1 Criar `hooks/useQuery.ts`
  - [ ] 4.2 Criar `components/Query/QueryForm.tsx`
  - [ ] 4.3 Criar `components/Query/ResponseDisplay.tsx` (com confidence badges)
  - [ ] 4.4 Criar `components/Query/SourceList.tsx`
  - [ ] 4.5 Criar `pages/QueryPage.tsx`
  - _Requirements: 3.1, 3.2, 3.3, 3.4, 3.5, 3.6, 3.7_

- [ ] 5. Navegação e Layout
  - [ ] 5.1 Atualizar Sidebar com links: Chat, Knowledge, Query
  - [ ] 5.2 Atualizar rotas em App.tsx
  - [ ] 5.3 Garantir responsividade em todas as páginas
  - _Requirements: 4.1, 4.2, 4.3, 5.1, 5.2, 5.3_

- [ ] 6. Testes
  - [ ] 6.1 Instalar e configurar MSW
  - [ ] 6.2 Testes de componente: ChatInput, UploadForm, QueryForm, SourceList
  - [ ] 6.3 Testes de hook: useChat, useKnowledge, useQuery
  - _Requirements: 7.1, 7.2, 7.3, 7.4_
