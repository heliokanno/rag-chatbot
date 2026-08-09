# Tasks: Backend Project Setup

## Tasks

- [ ] 1. Mover arquivos para `backend/`
  - [ ] 1.1 Mover pom.xml, mvnw, mvnw.cmd, .mvn/, src/, .jqwik-database para backend/
  - [ ] 1.2 Verificar que `cd backend && ./mvnw compile` funciona
  - _Requirements: 1.1, 1.2_

- [ ] 2. Remover frontend estático
  - [ ] 2.1 Deletar `backend/src/main/resources/static/`
  - [ ] 2.2 Atualizar SecurityConfig (remover permissões de recursos estáticos)
  - _Requirements: 2.1, 2.2, 2.3_

- [ ] 3. Configurar CORS
  - [ ] 3.1 Criar `config/CorsConfig.java`
  - [ ] 3.2 Adicionar property `cors.allowed-origins` no application.yml
  - _Requirements: 3.1, 3.2, 3.3, 3.4, 3.5_

- [ ] 4. Externalizar configuração do Ollama
  - [ ] 4.1 Criar/refatorar `config/OllamaConfig.java` com beans EmbeddingModel via Ollama
  - [ ] 4.2 Remover dependência/bean de AllMiniLmL6V2EmbeddingModel
  - [ ] 4.3 Atualizar application.yml com seção `ollama`
  - [ ] 4.4 Atualizar PgVectorEmbeddingStore para dimensão 768
  - _Requirements: 4.1, 4.2, 4.3, 4.4, 4.5_

- [ ] 5. Externalizar configuração do RAG
  - [ ] 5.1 Criar `config/RagProperties.java` com @ConfigurationProperties
  - [ ] 5.2 Atualizar application.yml com seção `rag`
  - [ ] 5.3 Refatorar DocumentIngestionService para usar RagProperties
  - [ ] 5.4 Refatorar UserScopedContentRetrieverFactory para usar RagProperties
  - _Requirements: 5.1, 5.2, 5.3, 5.4, 5.5_

- [ ] 6. Externalizar datasource
  - [ ] 6.1 Atualizar application.yml com variáveis DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD
  - _Requirements: 6.1, 6.2_

- [ ] 7. Verificar backward compatibility
  - [ ] 7.1 Executar todos os testes: `cd backend && ./mvnw test`
  - [ ] 7.2 Corrigir eventuais falhas de path ou configuração
  - _Requirements: 7.1, 7.2, 7.3_
