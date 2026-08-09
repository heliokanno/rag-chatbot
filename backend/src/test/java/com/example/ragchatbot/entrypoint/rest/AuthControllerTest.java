package com.example.ragchatbot.entrypoint.rest;

import com.example.ragchatbot.application.dto.LoginRequest;
import com.example.ragchatbot.application.dto.LoginResponse;
import com.example.ragchatbot.application.dto.RegisterRequest;
import com.example.ragchatbot.application.dto.RegisterResponse;
import com.example.ragchatbot.domain.exception.ConflictException;
import com.example.ragchatbot.infrastructure.exception.GlobalExceptionHandler;
import com.example.ragchatbot.domain.exception.ValidationException;
import com.example.ragchatbot.application.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    private MockMvc mockMvc;

    @Mock
    private AuthService authService;

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        AuthController authController = new AuthController(authService);
        mockMvc = MockMvcBuilders.standaloneSetup(authController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        objectMapper = new ObjectMapper();
    }

    // --- Register endpoint tests ---

    @Test
    void register_withValidRequest_shouldReturn201() throws Exception {
        RegisterRequest request = new RegisterRequest("testuser", "password123");
        RegisterResponse response = new RegisterResponse(1L, "testuser");
        when(authService.register(any(RegisterRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.username").value("testuser"));
    }

    @Test
    void register_withDuplicateUsername_shouldReturn409() throws Exception {
        RegisterRequest request = new RegisterRequest("existing", "password123");
        when(authService.register(any(RegisterRequest.class)))
                .thenThrow(new ConflictException("Username already taken"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Username already taken"))
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void register_withInvalidInput_shouldReturn400() throws Exception {
        RegisterRequest request = new RegisterRequest("ab", "short");
        when(authService.register(any(RegisterRequest.class)))
                .thenThrow(new ValidationException("Username must be between 3 and 50 characters"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Username must be between 3 and 50 characters"))
                .andExpect(jsonPath("$.status").value(400));
    }

    // --- Login endpoint tests ---

    @Test
    void login_withValidCredentials_shouldReturn200() throws Exception {
        LoginRequest request = new LoginRequest("testuser", "password123");
        LoginResponse response = new LoginResponse("jwt-token-value", 3600000L);
        when(authService.login(any(LoginRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token-value"))
                .andExpect(jsonPath("$.expiresIn").value(3600000));
    }

    @Test
    void login_withInvalidCredentials_shouldReturn401() throws Exception {
        LoginRequest request = new LoginRequest("testuser", "wrongpassword");
        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new BadCredentialsException("Invalid credentials"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid credentials"))
                .andExpect(jsonPath("$.status").value(401));
    }
}
