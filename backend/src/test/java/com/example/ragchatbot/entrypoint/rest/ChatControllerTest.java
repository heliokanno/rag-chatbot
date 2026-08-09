package com.example.ragchatbot.entrypoint.rest;

import com.example.ragchatbot.application.dto.ChatRequest;
import com.example.ragchatbot.application.dto.ChatResponse;
import com.example.ragchatbot.domain.entity.User;
import com.example.ragchatbot.infrastructure.exception.GlobalExceptionHandler;
import com.example.ragchatbot.application.service.ChatbotService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ChatControllerTest {

    private MockMvc mockMvc;

    @Mock
    private ChatbotService chatbotService;

    private ObjectMapper objectMapper;

    private User authenticatedUser;

    @BeforeEach
    void setUp() {
        ChatController chatController = new ChatController(chatbotService);
        mockMvc = MockMvcBuilders.standaloneSetup(chatController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalResolver())
                .build();
        objectMapper = new ObjectMapper();

        authenticatedUser = new User("testuser", "hashedpassword");
        authenticatedUser.setId(1L);
        AuthenticationPrincipalResolver.setUser(authenticatedUser);
    }

    @Test
    void chat_withValidMessage_shouldReturn200() throws Exception {
        UUID conversationId = UUID.randomUUID();
        ChatRequest request = new ChatRequest("Hello, how are you?", conversationId);
        ChatResponse response = new ChatResponse("I'm doing well!", conversationId);

        when(chatbotService.chat(eq(1L), eq(conversationId), eq("Hello, how are you?")))
                .thenReturn(response);

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response").value("I'm doing well!"))
                .andExpect(jsonPath("$.conversationId").value(conversationId.toString()));

        verify(chatbotService).chat(1L, conversationId, "Hello, how are you?");
    }

    @Test
    void chat_withNullConversationId_shouldReturn200() throws Exception {
        UUID newConversationId = UUID.randomUUID();
        ChatRequest request = new ChatRequest("Start a new chat", null);
        ChatResponse response = new ChatResponse("Hello! How can I help?", newConversationId);

        when(chatbotService.chat(eq(1L), eq(null), eq("Start a new chat")))
                .thenReturn(response);

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response").value("Hello! How can I help?"))
                .andExpect(jsonPath("$.conversationId").value(newConversationId.toString()));
    }

    @Test
    void chat_withNullMessage_shouldReturn400() throws Exception {
        ChatRequest request = new ChatRequest(null, UUID.randomUUID());

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Message is required"))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(chatbotService);
    }

    @Test
    void chat_withEmptyMessage_shouldReturn400() throws Exception {
        ChatRequest request = new ChatRequest("", UUID.randomUUID());

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Message is required"))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(chatbotService);
    }

    @Test
    void chat_withWhitespaceOnlyMessage_shouldReturn400() throws Exception {
        ChatRequest request = new ChatRequest("   \t\n  ", UUID.randomUUID());

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Message is required"))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(chatbotService);
    }
}
