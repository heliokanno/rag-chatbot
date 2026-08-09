# Requirements: Frontend Knowledge Platform

## Introduction

Interface React para a AI Development Knowledge Platform. Páginas de Chat, Knowledge Management (upload + listagem) e Query com filtros. Exibe source attribution e confidence levels.

Pré-requisito: `frontend/001-project-setup` concluído (auth, layout, API client, rotas).

---

## Requirements

### Requirement 1: Chat Page

1. DEVE existir uma página de Chat acessível via rota `/chat`.
2. Input de mensagem com máximo de 2000 caracteres e botão de envio.
3. Exibir histórico de mensagens em ordem cronológica.
4. Loading indicator enquanto aguarda resposta, botão de envio desabilitado.
5. Exibir notificação de erro em caso de falha.
6. Botão "Nova Conversa" para iniciar nova sessão.
7. Sidebar com lista de conversas anteriores (mais recente primeiro).
8. Desabilitar envio para mensagem vazia/whitespace.
9. Permitir deletar conversas.

### Requirement 2: Knowledge Management Page

1. DEVE existir uma página de Knowledge acessível via rota `/knowledge`.
2. Formulário de upload com campos:
   - File (obrigatório): seletor de arquivo
   - Domain (obrigatório): select com PROJECT, DEVELOPMENT
   - Category (obrigatório): select dinâmico baseado no domain selecionado
   - Source Type (obrigatório): select com MARKDOWN, TXT, PDF, DOCX, etc.
   - Project (opcional): input text
   - Version (opcional): input text
   - Language (opcional): input text
3. Progress indicator durante upload.
4. Após upload com sucesso, exibir `documentId` e `segmentCount`.
5. Lista de documentos ingeridos com colunas: filename, domain, category, sourceType, segmentCount, data.
6. Filtro por domain e category na listagem.
7. Aceitar apenas tipos de arquivo permitidos (.md, .txt, .pdf, .docx).

### Requirement 3: Query Page

1. DEVE existir uma página de Query acessível via rota `/query`.
2. Input de pergunta (obrigatório).
3. Seletores opcionais: domains (multi-select), categories (multi-select), topK (número).
4. Tabs ou toggle para escolher tipo de query: RAG (genérica), Project, Developer.
5. Exibir resposta com destaque do `confidenceLevel`:
   - KNOWN: badge verde
   - INFERENCE: badge azul
   - SUGGESTION: badge amarelo
   - UNKNOWN: badge cinza
6. Exibir lista de sources com: fileName, domain, category, similarity (%).
7. Loading state durante a consulta.

### Requirement 4: Responsividade

1. Todas as páginas DEVEM ser usáveis em viewports de 320px a 1920px.
2. Layout com sidebar colapsável em mobile.
3. Tabelas e listas com scroll horizontal em telas pequenas.

### Requirement 5: Navigation

1. Menu/sidebar DEVE conter links: Chat, Knowledge, Query.
2. Indicador visual da página ativa.
3. Botão de logout no header.

### Requirement 6: API Integration

1. Criar `services/chatService.ts` (sendMessage, listConversations, getConversation, deleteConversation).
2. Criar `services/knowledgeService.ts` (ingestDocument, listDocuments).
3. Criar `services/queryService.ts` (ragQuery, projectQuery, developerQuery).
4. Criar tipos em `types/chat.ts`, `types/knowledge.ts`, `types/query.ts`.
5. Tratar erros de API com mensagens user-friendly.

### Requirement 7: Testes

1. Testes de componente: ChatInput, UploadForm, QueryForm, SourceList.
2. Testes de hook: useChat, useKnowledge, useQuery.
3. Usar MSW para mock de API nos testes.
4. Coverage mínimo: componentes críticos de interação.
