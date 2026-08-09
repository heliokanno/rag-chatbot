# Requirements: Frontend Knowledge Platform

## Introduction

Interface React para a AI Development Knowledge Platform seguindo Clean Architecture. Páginas de Chat, Knowledge Management (upload + listagem) e Query com filtros. Usa TanStack Query para estado remoto, React Hook Form + Zod para formulários. Exibe source attribution e confidence levels.

Pré-requisito: `frontend/001-project-setup` concluído (auth, layout, API client, rotas, Clean Architecture base).

---

## Requirements

### Chat Page

WHEN a user navigates to `/chat`
THE SYSTEM SHALL display the Chat page

WHEN a user types a message
THE SYSTEM SHALL enforce a maximum of 2000 characters via Zod validation and provide a send button

WHEN displaying messages
THE SYSTEM SHALL show the history in chronological order

WHEN waiting for a response from the API
THE SYSTEM SHALL show a loading indicator and disable the send button

WHEN an API error occurs during chat
THE SYSTEM SHALL display an error notification

WHEN a user clicks "Nova Conversa"
THE SYSTEM SHALL start a new conversation session

WHEN displaying the sidebar
THE SYSTEM SHALL list previous conversations (most recent first) using TanStack Query for data fetching

WHEN a user tries to send an empty or whitespace-only message
THE SYSTEM SHALL disable the send action

WHEN a user deletes a conversation
THE SYSTEM SHALL remove it from the list and invalidate the query cache

### Knowledge Management Page

WHEN a user navigates to `/knowledge`
THE SYSTEM SHALL display the Knowledge Management page

WHEN uploading a document
THE SYSTEM SHALL show a form built with React Hook Form with fields: File (required), Domain (required: PROJECT/DEVELOPMENT), Category (required: dynamic based on domain), Source Type (required), Project (optional), Version (optional), Language (optional)

WHEN validating the upload form
THE SYSTEM SHALL use a Zod schema enforcing required fields and allowed file types

WHEN upload is in progress
THE SYSTEM SHALL show a progress indicator via TanStack Query mutation state

WHEN upload succeeds
THE SYSTEM SHALL display the returned `documentId` and `segmentCount` and invalidate the documents query cache

WHEN listing ingested documents
THE SYSTEM SHALL use TanStack Query to fetch and show columns: filename, domain, category, sourceType, segmentCount, date

WHEN filtering documents
THE SYSTEM SHALL support filtering by domain and category via query parameters

WHEN selecting a file for upload
THE SYSTEM SHALL accept only allowed types (.md, .txt, .pdf, .docx)

### Query Page

WHEN a user navigates to `/query`
THE SYSTEM SHALL display the Query page

WHEN submitting a query
THE SYSTEM SHALL require a question input validated with Zod (non-empty string)

WHEN configuring query parameters
THE SYSTEM SHALL offer optional selectors: domains (multi-select), categories (multi-select), topK (number)

WHEN choosing the query type
THE SYSTEM SHALL provide tabs or toggle for: RAG (generic), Project, Developer

WHEN displaying the response with confidence level KNOWN
THE SYSTEM SHALL show a green badge

WHEN displaying the response with confidence level INFERENCE
THE SYSTEM SHALL show a blue badge

WHEN displaying the response with confidence level SUGGESTION
THE SYSTEM SHALL show a yellow badge

WHEN displaying the response with confidence level UNKNOWN
THE SYSTEM SHALL show a gray badge

WHEN displaying sources
THE SYSTEM SHALL list: fileName, domain, category, similarity (%)

WHEN a query is being processed
THE SYSTEM SHALL show a loading state via TanStack Query mutation state

### Responsividade

WHEN rendering on viewports from 320px to 1920px
THE SYSTEM SHALL ensure all pages are usable

WHEN displaying on mobile viewports
THE SYSTEM SHALL make the sidebar collapsible

WHEN tables or lists overflow on small screens
THE SYSTEM SHALL enable horizontal scrolling

### Navigation

WHEN displaying the menu/sidebar
THE SYSTEM SHALL contain links: Chat, Knowledge, Query

WHEN on a specific page
THE SYSTEM SHALL highlight the active page link

WHEN a user wants to log out
THE SYSTEM SHALL provide a logout button in the header

### API Integration (Infrastructure Layer)

WHEN communicating with the chat API
THE SYSTEM SHALL implement `ChatRepository` interface in `infrastructure/repositories/` with methods: sendMessage, listConversations, getConversation, deleteConversation

WHEN communicating with the knowledge API
THE SYSTEM SHALL implement `KnowledgeRepository` interface in `infrastructure/repositories/` with methods: ingestDocument, listDocuments

WHEN communicating with the query API
THE SYSTEM SHALL implement `QueryRepository` interface in `infrastructure/repositories/` with methods: ragQuery, projectQuery, developerQuery

WHEN defining domain entities
THE SYSTEM SHALL place TypeScript interfaces in `domain/entities/` (Chat, Conversation, KnowledgeDocument, QueryResponse, SourceInfo, ConfidenceLevel)

WHEN defining repository contracts
THE SYSTEM SHALL place interfaces in `domain/contracts/`

WHEN accessing infrastructure from the presentation layer
THE SYSTEM SHALL go through use cases in `application/`

WHEN an API error occurs
THE SYSTEM SHALL display user-friendly error messages via TanStack Query error state

### Testes

WHEN testing components
THE SYSTEM SHALL include tests for: ChatInput, UploadForm, QueryForm, SourceList

WHEN testing hooks
THE SYSTEM SHALL include tests for: useChat, useKnowledge, useQuery

WHEN mocking API requests in tests
THE SYSTEM SHALL use MSW (Mock Service Worker)

WHEN measuring test coverage
THE SYSTEM SHALL cover critical interaction components
