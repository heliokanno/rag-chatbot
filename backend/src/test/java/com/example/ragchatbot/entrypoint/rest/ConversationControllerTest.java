package com.example.ragchatbot.entrypoint.rest;

import com.example.ragchatbot.application.dto.ConversationSummary;
import com.example.ragchatbot.application.dto.MessageDto;
import com.example.ragchatbot.domain.entity.User;
import com.example.ragchatbot.infrastructure.exception.GlobalExceptionHandler;
import com.example.ragchatbot.domain.exception.ResourceNotFoundException;
import com.example.ragchatbot.application.service.ConversationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ConversationControllerTest {

    private MockMvc mockMvc;

    @Mock
    private ConversationService conversationService;

    private User authenticatedUser;

    @BeforeEach
    void setUp() {
        ConversationController controller = new ConversationController(conversationService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(
                        new AuthenticationPrincipalResolver(),
                        new PageableHandlerMethodArgumentResolver())
                .build();

        authenticatedUser = new User("testuser", "hashedpassword");
        authenticatedUser.setId(1L);
        AuthenticationPrincipalResolver.setUser(authenticatedUser);
    }

    @Test
    void listConversations_shouldReturnPaginatedList() throws Exception {
        UUID convId = UUID.randomUUID();
        Instant now = Instant.now();
        ConversationSummary summary = new ConversationSummary(convId, "Hello, how are you?", now);
        Page<ConversationSummary> page = new PageImpl<>(List.of(summary), PageRequest.of(0, 20), 1);

        when(conversationService.listConversations(eq(1L), any(Pageable.class)))
                .thenReturn(page);

        mockMvc.perform(get("/api/conversations")
                        .param("page", "0")
                        .param("size", "20")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(convId.toString()))
                .andExpect(jsonPath("$.content[0].preview").value("Hello, how are you?"))
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(conversationService).listConversations(eq(1L), any(Pageable.class));
    }

    @Test
    void listConversations_emptyList_shouldReturn200WithEmptyContent() throws Exception {
        Page<ConversationSummary> emptyPage = new PageImpl<>(List.of(), PageRequest.of(0, 20), 0);

        when(conversationService.listConversations(eq(1L), any(Pageable.class)))
                .thenReturn(emptyPage);

        mockMvc.perform(get("/api/conversations")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void getConversation_shouldReturnPaginatedMessages() throws Exception {
        UUID convId = UUID.randomUUID();
        Instant now = Instant.now();
        MessageDto message1 = new MessageDto(1L, "USER", "Hello", now);
        MessageDto message2 = new MessageDto(2L, "AI", "Hi there!", now.plusSeconds(1));
        Page<MessageDto> page = new PageImpl<>(List.of(message1, message2), PageRequest.of(0, 50), 2);

        when(conversationService.getConversation(eq(1L), eq(convId), any(Pageable.class)))
                .thenReturn(page);

        mockMvc.perform(get("/api/conversations/{id}", convId)
                        .param("page", "0")
                        .param("size", "50")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].role").value("USER"))
                .andExpect(jsonPath("$.content[0].content").value("Hello"))
                .andExpect(jsonPath("$.content[1].id").value(2))
                .andExpect(jsonPath("$.content[1].role").value("AI"))
                .andExpect(jsonPath("$.content[1].content").value("Hi there!"))
                .andExpect(jsonPath("$.totalElements").value(2));

        verify(conversationService).getConversation(eq(1L), eq(convId), any(Pageable.class));
    }

    @Test
    void getConversation_notFound_shouldReturn404() throws Exception {
        UUID convId = UUID.randomUUID();

        when(conversationService.getConversation(eq(1L), eq(convId), any(Pageable.class)))
                .thenThrow(new ResourceNotFoundException("Conversation not found"));

        mockMvc.perform(get("/api/conversations/{id}", convId)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Conversation not found"))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getConversation_accessDenied_shouldReturn403() throws Exception {
        UUID convId = UUID.randomUUID();

        when(conversationService.getConversation(eq(1L), eq(convId), any(Pageable.class)))
                .thenThrow(new AccessDeniedException("Access denied"));

        mockMvc.perform(get("/api/conversations/{id}", convId)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Access denied"))
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void deleteConversation_shouldReturn204() throws Exception {
        UUID convId = UUID.randomUUID();

        doNothing().when(conversationService).deleteConversation(1L, convId);

        mockMvc.perform(delete("/api/conversations/{id}", convId))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(conversationService).deleteConversation(1L, convId);
    }

    @Test
    void deleteConversation_notFound_shouldReturn404() throws Exception {
        UUID convId = UUID.randomUUID();

        doThrow(new ResourceNotFoundException("Conversation not found"))
                .when(conversationService).deleteConversation(1L, convId);

        mockMvc.perform(delete("/api/conversations/{id}", convId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Conversation not found"))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void deleteConversation_accessDenied_shouldReturn403() throws Exception {
        UUID convId = UUID.randomUUID();

        doThrow(new AccessDeniedException("Access denied"))
                .when(conversationService).deleteConversation(1L, convId);

        mockMvc.perform(delete("/api/conversations/{id}", convId))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Access denied"))
                .andExpect(jsonPath("$.status").value(403));
    }
}
