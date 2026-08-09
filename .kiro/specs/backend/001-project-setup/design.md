# Design: Backend Project Setup

Status: **COMPLETED**

## Overview

Reestruturação do projeto Spring Boot para funcionar como API REST pura dentro do diretório `backend/` do monorepo. Externalização completa de configurações e preparação para a Knowledge Platform.

## Alterações

### 1. Movimentação de Arquivos

```
# De (raiz) → Para (backend/)
pom.xml          → backend/pom.xml
mvnw             → backend/mvnw
mvnw.cmd         → backend/mvnw.cmd
.mvn/            → backend/.mvn/
src/             → backend/src/
.jqwik-database  → backend/.jqwik-database
```

### 2. Remoção do Frontend Estático

Deletar:
- `backend/src/main/resources/static/` (inteiro)

### 3. Novo: CorsConfig.java

```java
@Configuration
public class CorsConfig implements WebMvcConfigurer {
    @Value("${cors.allowed-origins:http://localhost:5173,http://localhost:3000}")
    private String[] allowedOrigins;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("Authorization", "Content-Type")
                .allowCredentials(true);
    }
}
```

### 4. Refatorar: RagConfiguration.java → OllamaConfig.java

Substituir `AllMiniLmL6V2EmbeddingModel` por Ollama embedding model:

```java
@Configuration
public class OllamaConfig {
    @Bean
    public EmbeddingModel embeddingModel(
            @Value("${ollama.base-url}") String baseUrl,
            @Value("${ollama.embedding-model}") String modelName) {
        return OllamaEmbeddingModel.builder()
                .baseUrl(baseUrl)
                .modelName(modelName)
                .build();
    }

    // ChatLanguageModel já provido pelo langchain4j-ollama-spring-boot-starter
}
```

### 5. Novo: RagProperties.java

```java
@ConfigurationProperties(prefix = "rag")
public record RagProperties(
    int chunkSize,
    int chunkOverlap,
    int topK,
    double similarityThreshold,
    String documentsPath
) {}
```

### 6. Atualizar: application.yml

```yaml
spring:
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:ragchatbot}
    username: ${DB_USER:raguser}
    password: ${DB_PASSWORD:ragpass}

ollama:
  base-url: ${OLLAMA_BASE_URL:http://localhost:11434}
  chat-model: ${OLLAMA_CHAT_MODEL:qwen3}
  embedding-model: ${OLLAMA_EMBEDDING_MODEL:nomic-embed-text}

rag:
  chunk-size: ${RAG_CHUNK_SIZE:500}
  chunk-overlap: ${RAG_CHUNK_OVERLAP:50}
  top-k: ${RAG_TOP_K:5}
  similarity-threshold: ${RAG_SIMILARITY_THRESHOLD:0.6}
  documents-path: classpath:documents/

cors:
  allowed-origins: ${CORS_ALLOWED_ORIGINS:http://localhost:5173,http://localhost:3000}
```

### 7. Atualizar: SecurityConfig.java

Remover:
```java
.requestMatchers("/", "/index.html", "/chat.html", "/css/**", "/js/**").permitAll()
```

### 8. Atualizar: PgVectorEmbeddingStore

Dimensão muda de 384 para 768 (nomic-embed-text). Isso requer recriar a tabela `embeddings` ou criar migration para alter.

**Decisão**: Como a tabela é gerenciada pelo LangChain4j (`createTable: true`), ao mudar a dimensão o store recriará a tabela. Documentos antigos (384 dims) serão perdidos e precisam ser re-ingeridos. Isso é aceitável para desenvolvimento.

### 9. Atualizar: DocumentIngestionService

Usar `RagProperties` em vez de constantes:
```java
// Antes:
private static final int SEGMENT_SIZE = 500;
private static final int SEGMENT_OVERLAP = 50;

// Depois:
private final RagProperties ragProperties;
// ... usar ragProperties.chunkSize() e ragProperties.chunkOverlap()
```

### 10. Atualizar: UserScopedContentRetrieverFactory

Usar `RagProperties`:
```java
// Antes:
.maxResults(5)
.minScore(0.6)

// Depois:
.maxResults(ragProperties.topK())
.minScore(ragProperties.similarityThreshold())
```
