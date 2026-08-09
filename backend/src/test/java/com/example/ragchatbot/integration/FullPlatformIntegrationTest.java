package com.example.ragchatbot.integration;

import com.example.ragchatbot.application.dto.*;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.output.FinishReason;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.model.output.TokenUsage;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("integration")
@TestMethodOrder(MethodOrderer.MethodName.class)
class FullPlatformIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("pgvector/pgvector:pg16")
            .withDatabaseName("ragchatbot_test")
            .withUsername("testuser")
            .withPassword("testpass");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @TestConfiguration
    static class TestConfig {
        @Bean
        @Primary
        public ChatLanguageModel chatLanguageModel() {
            return new ChatLanguageModel() {
                @Override
                public Response<AiMessage> generate(java.util.List<ChatMessage> messages) {
                    return new Response<>(
                            AiMessage.from("This is a test response"),
                            new TokenUsage(10, 10),
                            FinishReason.STOP
                    );
                }
            };
        }

        @Bean
        @Primary
        public EmbeddingModel embeddingModel() {
            return new EmbeddingModel() {
                @Override
                public Response<Embedding> embed(String text) {
                    float[] vector = new float[768];
                    vector[0] = 0.1f;
                    return Response.from(Embedding.from(vector));
                }

                @Override
                public Response<Embedding> embed(TextSegment textSegment) {
                    return embed(textSegment.text());
                }

                @Override
                public Response<List<Embedding>> embedAll(List<TextSegment> textSegments) {
                    List<Embedding> embeddings = textSegments.stream()
                            .map(seg -> Embedding.from(new float[768]))
                            .collect(Collectors.toList());
                    return Response.from(embeddings);
                }

                @Override
                public int dimension() {
                    return 768;
                }
            };
        }
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @LocalServerPort
    private int port;

    // --- Helper methods ---

    private String baseUrl() {
        return "http://localhost:" + port;
    }

    private HttpHeaders authHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    private String registerAndLogin(String username, String password) {
        // Register
        RegisterRequest registerReq = new RegisterRequest(username, password);
        ResponseEntity<RegisterResponse> registerResp = restTemplate.postForEntity(
                baseUrl() + "/api/auth/register",
                registerReq,
                RegisterResponse.class);
        assertThat(registerResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(registerResp.getBody()).isNotNull();
        assertThat(registerResp.getBody().username()).isEqualTo(username);

        // Login
        LoginRequest loginReq = new LoginRequest(username, password);
        ResponseEntity<LoginResponse> loginResp = restTemplate.postForEntity(
                baseUrl() + "/api/auth/login",
                loginReq,
                LoginResponse.class);
        assertThat(loginResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(loginResp.getBody()).isNotNull();
        assertThat(loginResp.getBody().token()).isNotBlank();

        return loginResp.getBody().token();
    }

    // --- Test: Full platform flow ---

    @Test
    void test01_fullPlatformFlow() {
        // 1. Register user A
        String tokenA = registerAndLogin("userA_flow", "password123");

        // 2. Send chat message (new conversation) → get conversationId
        com.example.ragchatbot.application.dto.ChatRequest chatReq1 = new com.example.ragchatbot.application.dto.ChatRequest("Hello, what is AI?", null);
        HttpEntity<com.example.ragchatbot.application.dto.ChatRequest> chatEntity1 = new HttpEntity<>(chatReq1, authHeaders(tokenA));
        ResponseEntity<com.example.ragchatbot.application.dto.ChatResponse> chatResp1 = restTemplate.exchange(
                baseUrl() + "/api/chat",
                HttpMethod.POST,
                chatEntity1,
                com.example.ragchatbot.application.dto.ChatResponse.class);
        assertThat(chatResp1.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(chatResp1.getBody()).isNotNull();
        assertThat(chatResp1.getBody().response()).isNotBlank();
        UUID conversationId = chatResp1.getBody().conversationId();
        assertThat(conversationId).isNotNull();

        // 3. Send follow-up message to same conversation
        com.example.ragchatbot.application.dto.ChatRequest chatReq2 = new com.example.ragchatbot.application.dto.ChatRequest("Tell me more about machine learning", conversationId);
        HttpEntity<com.example.ragchatbot.application.dto.ChatRequest> chatEntity2 = new HttpEntity<>(chatReq2, authHeaders(tokenA));
        ResponseEntity<com.example.ragchatbot.application.dto.ChatResponse> chatResp2 = restTemplate.exchange(
                baseUrl() + "/api/chat",
                HttpMethod.POST,
                chatEntity2,
                com.example.ragchatbot.application.dto.ChatResponse.class);
        assertThat(chatResp2.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(chatResp2.getBody()).isNotNull();
        assertThat(chatResp2.getBody().conversationId()).isEqualTo(conversationId);

        // 4. List conversations → verify 1 conversation
        HttpEntity<Void> getEntity = new HttpEntity<>(authHeaders(tokenA));
        ResponseEntity<Map> listResp = restTemplate.exchange(
                baseUrl() + "/api/conversations",
                HttpMethod.GET,
                getEntity,
                Map.class);
        assertThat(listResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(listResp.getBody()).isNotNull();
        List<?> content = (List<?>) listResp.getBody().get("content");
        assertThat(content).hasSize(1);

        // 5. Get conversation messages → verify messages present
        ResponseEntity<Map> messagesResp = restTemplate.exchange(
                baseUrl() + "/api/conversations/" + conversationId,
                HttpMethod.GET,
                getEntity,
                Map.class);
        assertThat(messagesResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(messagesResp.getBody()).isNotNull();
        List<?> messages = (List<?>) messagesResp.getBody().get("content");
        // Should have at least 4 messages (2 user + 2 AI)
        assertThat(messages.size()).isGreaterThanOrEqualTo(4);

        // 6. Delete conversation → verify 204
        ResponseEntity<Void> deleteResp = restTemplate.exchange(
                baseUrl() + "/api/conversations/" + conversationId,
                HttpMethod.DELETE,
                getEntity,
                Void.class);
        assertThat(deleteResp.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        // 7. List conversations → verify empty
        ResponseEntity<Map> listResp2 = restTemplate.exchange(
                baseUrl() + "/api/conversations",
                HttpMethod.GET,
                getEntity,
                Map.class);
        assertThat(listResp2.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<?> content2 = (List<?>) listResp2.getBody().get("content");
        assertThat(content2).isEmpty();
    }

    @Test
    void test02_userIsolation() {
        // 1. Register and login user A
        String tokenA = registerAndLogin("userA_isolation", "password123");

        // 2. User A creates a conversation
        com.example.ragchatbot.application.dto.ChatRequest chatReq = new com.example.ragchatbot.application.dto.ChatRequest("Hello from user A", null);
        HttpEntity<com.example.ragchatbot.application.dto.ChatRequest> chatEntity = new HttpEntity<>(chatReq, authHeaders(tokenA));
        ResponseEntity<com.example.ragchatbot.application.dto.ChatResponse> chatResp = restTemplate.exchange(
                baseUrl() + "/api/chat",
                HttpMethod.POST,
                chatEntity,
                com.example.ragchatbot.application.dto.ChatResponse.class);
        assertThat(chatResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        UUID conversationIdA = chatResp.getBody().conversationId();

        // 3. Register and login user B
        String tokenB = registerAndLogin("userB_isolation", "password456");

        // 4. Verify user B's conversation list is empty
        HttpEntity<Void> getBEntity = new HttpEntity<>(authHeaders(tokenB));
        ResponseEntity<Map> listRespB = restTemplate.exchange(
                baseUrl() + "/api/conversations",
                HttpMethod.GET,
                getBEntity,
                Map.class);
        assertThat(listRespB.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<?> contentB = (List<?>) listRespB.getBody().get("content");
        assertThat(contentB).isEmpty();

        // 5. Verify user B cannot access user A's conversation
        ResponseEntity<Map> accessResp = restTemplate.exchange(
                baseUrl() + "/api/conversations/" + conversationIdA,
                HttpMethod.GET,
                getBEntity,
                Map.class);
        // Should return 403 (Access denied)
        assertThat(accessResp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void test03_fileUploadFlow() {
        // 1. Register and login
        String token = registerAndLogin("upload_user", "password123");

        // 2. Upload a .txt file with known content
        HttpHeaders uploadHeaders = new HttpHeaders();
        uploadHeaders.setBearerAuth(token);
        uploadHeaders.setContentType(MediaType.MULTIPART_FORM_DATA);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new ClassPathResource("test-documents/test.txt"));

        HttpEntity<MultiValueMap<String, Object>> uploadEntity = new HttpEntity<>(body, uploadHeaders);
        ResponseEntity<UploadResponse> uploadResp = restTemplate.exchange(
                baseUrl() + "/api/documents/upload",
                HttpMethod.POST,
                uploadEntity,
                UploadResponse.class);
        assertThat(uploadResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(uploadResp.getBody()).isNotNull();
        assertThat(uploadResp.getBody().documentId()).isNotNull();
        assertThat(uploadResp.getBody().segmentCount()).isGreaterThan(0);

        // 3. Upload duplicate file → verify 409
        ResponseEntity<Map> duplicateResp = restTemplate.exchange(
                baseUrl() + "/api/documents/upload",
                HttpMethod.POST,
                uploadEntity,
                Map.class);
        assertThat(duplicateResp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // 4. Upload unsupported file type → verify 415
        MultiValueMap<String, Object> unsupportedBody = new LinkedMultiValueMap<>();
        unsupportedBody.add("file", new UnsupportedFileResource("test.exe", "application/octet-stream", "binary content".getBytes()));

        HttpEntity<MultiValueMap<String, Object>> unsupportedEntity = new HttpEntity<>(unsupportedBody, uploadHeaders);
        ResponseEntity<Map> unsupportedResp = restTemplate.exchange(
                baseUrl() + "/api/documents/upload",
                HttpMethod.POST,
                unsupportedEntity,
                Map.class);
        assertThat(unsupportedResp.getStatusCode()).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);

        // 5. Upload empty file → verify 400
        MultiValueMap<String, Object> emptyBody = new LinkedMultiValueMap<>();
        emptyBody.add("file", new UnsupportedFileResource("empty.txt", "text/plain", new byte[0]));

        HttpEntity<MultiValueMap<String, Object>> emptyEntity = new HttpEntity<>(emptyBody, uploadHeaders);
        ResponseEntity<Map> emptyResp = restTemplate.exchange(
                baseUrl() + "/api/documents/upload",
                HttpMethod.POST,
                emptyEntity,
                Map.class);
        assertThat(emptyResp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void test04_authenticationRequired() {
        // Attempt to access chat without token → 403 (Spring Security default for unauthenticated stateless API)
        com.example.ragchatbot.application.dto.ChatRequest chatReq = new com.example.ragchatbot.application.dto.ChatRequest("Hello", null);
        HttpHeaders noAuthHeaders = new HttpHeaders();
        noAuthHeaders.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<com.example.ragchatbot.application.dto.ChatRequest> chatEntity = new HttpEntity<>(chatReq, noAuthHeaders);

        ResponseEntity<Map> resp = restTemplate.exchange(
                baseUrl() + "/api/chat",
                HttpMethod.POST,
                chatEntity,
                Map.class);
        assertThat(resp.getStatusCode()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    @Test
    void test05_registrationValidation() {
        // Short username → 400
        RegisterRequest shortUsername = new RegisterRequest("ab", "password123");
        ResponseEntity<Map> resp1 = restTemplate.postForEntity(
                baseUrl() + "/api/auth/register",
                shortUsername,
                Map.class);
        assertThat(resp1.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        // Short password → 400
        RegisterRequest shortPassword = new RegisterRequest("validuser", "short");
        ResponseEntity<Map> resp2 = restTemplate.postForEntity(
                baseUrl() + "/api/auth/register",
                shortPassword,
                Map.class);
        assertThat(resp2.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        // Duplicate username → 409
        registerAndLogin("duplicate_user", "password123");
        RegisterRequest duplicate = new RegisterRequest("duplicate_user", "anotherpassword");
        ResponseEntity<Map> resp3 = restTemplate.postForEntity(
                baseUrl() + "/api/auth/register",
                duplicate,
                Map.class);
        assertThat(resp3.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void test06_invalidCredentials() {
        // Register a user
        registerAndLogin("cred_user", "password123");

        // Wrong password → 401
        LoginRequest wrongPassword = new LoginRequest("cred_user", "wrongpassword");
        ResponseEntity<Map> resp = restTemplate.postForEntity(
                baseUrl() + "/api/auth/login",
                wrongPassword,
                Map.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        // Non-existent user → 401
        LoginRequest nonExistent = new LoginRequest("nonexistent_user", "password123");
        ResponseEntity<Map> resp2 = restTemplate.postForEntity(
                baseUrl() + "/api/auth/login",
                nonExistent,
                Map.class);
        assertThat(resp2.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void test07_emptyMessageRejected() {
        String token = registerAndLogin("msg_user", "password123");

        // Empty message → 400
        com.example.ragchatbot.application.dto.ChatRequest emptyReq = new com.example.ragchatbot.application.dto.ChatRequest("", null);
        HttpEntity<com.example.ragchatbot.application.dto.ChatRequest> entity = new HttpEntity<>(emptyReq, authHeaders(token));
        ResponseEntity<Map> resp = restTemplate.exchange(
                baseUrl() + "/api/chat",
                HttpMethod.POST,
                entity,
                Map.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        // Whitespace-only message → 400
        com.example.ragchatbot.application.dto.ChatRequest whitespaceReq = new com.example.ragchatbot.application.dto.ChatRequest("   \t\n  ", null);
        HttpEntity<com.example.ragchatbot.application.dto.ChatRequest> entity2 = new HttpEntity<>(whitespaceReq, authHeaders(token));
        ResponseEntity<Map> resp2 = restTemplate.exchange(
                baseUrl() + "/api/chat",
                HttpMethod.POST,
                entity2,
                Map.class);
        assertThat(resp2.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
