package com.example.ragchatbot.entrypoint.rest;

import com.example.ragchatbot.application.dto.KnowledgeQueryRequest;
import com.example.ragchatbot.application.dto.KnowledgeQueryResponse;
import com.example.ragchatbot.application.dto.SourceInfo;
import com.example.ragchatbot.application.service.KnowledgeQueryService;
import com.example.ragchatbot.domain.entity.User;
import com.example.ragchatbot.infrastructure.exception.GlobalExceptionHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ProjectQueryControllerTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @Mock
    private KnowledgeQueryService knowledgeQueryService;

    private User authenticatedUser;

    @BeforeEach
    void setUp() {
        ProjectQueryController controller = new ProjectQueryController(knowledgeQueryService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalResolver())
                .build();

        objectMapper = new ObjectMapper();

        authenticatedUser = new User("testuser", "hashedpassword");
        authenticatedUser.setId(1L);
        AuthenticationPrincipalResolver.setUser(authenticatedUser);
    }

    @Test
    @DisplayName("POST /api/project/query — deve retornar resposta com domínios PROJECT e DEVELOPMENT")
    void query_withValidRequest_shouldReturn200() throws Exception {
        KnowledgeQueryResponse expectedResponse = new KnowledgeQueryResponse(
                "A arquitetura segue Clean Architecture.",
                "KNOWN",
                List.of(new SourceInfo("requirements.md", "PROJECT", "BUSINESS_RULES", "MARKDOWN", "knowledge/project/requirements.md", 0.92))
        );

        when(knowledgeQueryService.query(eq(1L), any(KnowledgeQueryRequest.class)))
                .thenReturn(expectedResponse);

        KnowledgeQueryRequest request = new KnowledgeQueryRequest(
                "Quais são os requisitos do sistema?",
                List.of("GENERAL"),
                List.of("BUSINESS_RULES"),
                5
        );

        mockMvc.perform(post("/api/project/query")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("A arquitetura segue Clean Architecture."))
                .andExpect(jsonPath("$.confidenceLevel").value("KNOWN"))
                .andExpect(jsonPath("$.sources[0].fileName").value("requirements.md"));
    }

    @Test
    @DisplayName("POST /api/project/query — deve sobrescrever domains para PROJECT e DEVELOPMENT")
    void query_shouldOverrideDomains() throws Exception {
        KnowledgeQueryResponse expectedResponse = new KnowledgeQueryResponse(
                "Resposta de teste.",
                "KNOWN",
                List.of()
        );

        when(knowledgeQueryService.query(eq(1L), any(KnowledgeQueryRequest.class)))
                .thenReturn(expectedResponse);

        KnowledgeQueryRequest request = new KnowledgeQueryRequest(
                "Pergunta de teste",
                List.of("IGNORED_DOMAIN"),
                List.of("ARCHITECTURE"),
                3
        );

        mockMvc.perform(post("/api/project/query")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        ArgumentCaptor<KnowledgeQueryRequest> captor = ArgumentCaptor.forClass(KnowledgeQueryRequest.class);
        verify(knowledgeQueryService).query(eq(1L), captor.capture());

        KnowledgeQueryRequest captured = captor.getValue();
        assertThat(captured.domains()).containsExactly("PROJECT", "DEVELOPMENT");
        assertThat(captured.question()).isEqualTo("Pergunta de teste");
        assertThat(captured.categories()).containsExactly("ARCHITECTURE");
        assertThat(captured.topK()).isEqualTo(3);
    }

    @Test
    @DisplayName("POST /api/project/query — deve preservar categories e topK do request original")
    void query_shouldPreserveCategoriesAndTopK() throws Exception {
        KnowledgeQueryResponse expectedResponse = new KnowledgeQueryResponse(
                "Resposta.", "INFERENCE", List.of()
        );

        when(knowledgeQueryService.query(eq(1L), any(KnowledgeQueryRequest.class)))
                .thenReturn(expectedResponse);

        KnowledgeQueryRequest request = new KnowledgeQueryRequest(
                "Como funciona o deploy?",
                null,
                List.of("INFRASTRUCTURE", "CI_CD"),
                10
        );

        mockMvc.perform(post("/api/project/query")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        ArgumentCaptor<KnowledgeQueryRequest> captor = ArgumentCaptor.forClass(KnowledgeQueryRequest.class);
        verify(knowledgeQueryService).query(eq(1L), captor.capture());

        KnowledgeQueryRequest captured = captor.getValue();
        assertThat(captured.categories()).containsExactly("INFRASTRUCTURE", "CI_CD");
        assertThat(captured.topK()).isEqualTo(10);
    }

    @Test
    @DisplayName("POST /api/project/query — deve usar o userId do usuário autenticado")
    void query_shouldUseAuthenticatedUserId() throws Exception {
        KnowledgeQueryResponse expectedResponse = new KnowledgeQueryResponse(
                "Resposta.", "KNOWN", List.of()
        );

        when(knowledgeQueryService.query(eq(1L), any(KnowledgeQueryRequest.class)))
                .thenReturn(expectedResponse);

        KnowledgeQueryRequest request = new KnowledgeQueryRequest(
                "Qual a stack?",
                null,
                null,
                null
        );

        mockMvc.perform(post("/api/project/query")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        verify(knowledgeQueryService).query(eq(1L), any(KnowledgeQueryRequest.class));
    }
}
