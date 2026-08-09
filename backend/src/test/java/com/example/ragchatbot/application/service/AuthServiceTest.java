package com.example.ragchatbot.application.service;

import com.example.ragchatbot.application.dto.LoginRequest;
import com.example.ragchatbot.application.dto.LoginResponse;
import com.example.ragchatbot.application.dto.RegisterRequest;
import com.example.ragchatbot.application.dto.RegisterResponse;
import com.example.ragchatbot.domain.entity.User;
import com.example.ragchatbot.domain.exception.ConflictException;
import com.example.ragchatbot.domain.exception.ValidationException;
import com.example.ragchatbot.infrastructure.persistence.UserRepository;
import com.example.ragchatbot.infrastructure.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, jwtUtil);
    }

    // --- Registration tests ---

    @Test
    void register_withValidInput_shouldCreateUser() {
        RegisterRequest request = new RegisterRequest("validuser", "password123");
        when(userRepository.existsByUsername("validuser")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("$2a$10$hashedpassword");
        User savedUser = new User("validuser", "$2a$10$hashedpassword");
        savedUser.setId(1L);
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        RegisterResponse response = authService.register(request);

        assertEquals(1L, response.id());
        assertEquals("validuser", response.username());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_withUsernameTooShort_shouldThrowValidationException() {
        RegisterRequest request = new RegisterRequest("ab", "password123");

        ValidationException ex = assertThrows(ValidationException.class,
                () -> authService.register(request));
        assertEquals("Username must be between 3 and 50 characters", ex.getMessage());
    }

    @Test
    void register_withUsernameTooLong_shouldThrowValidationException() {
        String longUsername = "a".repeat(51);
        RegisterRequest request = new RegisterRequest(longUsername, "password123");

        ValidationException ex = assertThrows(ValidationException.class,
                () -> authService.register(request));
        assertEquals("Username must be between 3 and 50 characters", ex.getMessage());
    }

    @Test
    void register_withNullUsername_shouldThrowValidationException() {
        RegisterRequest request = new RegisterRequest(null, "password123");

        ValidationException ex = assertThrows(ValidationException.class,
                () -> authService.register(request));
        assertEquals("Username must be between 3 and 50 characters", ex.getMessage());
    }

    @Test
    void register_withPasswordTooShort_shouldThrowValidationException() {
        RegisterRequest request = new RegisterRequest("validuser", "short");

        ValidationException ex = assertThrows(ValidationException.class,
                () -> authService.register(request));
        assertEquals("Password must be at least 8 characters", ex.getMessage());
    }

    @Test
    void register_withNullPassword_shouldThrowValidationException() {
        RegisterRequest request = new RegisterRequest("validuser", null);

        ValidationException ex = assertThrows(ValidationException.class,
                () -> authService.register(request));
        assertEquals("Password must be at least 8 characters", ex.getMessage());
    }

    @Test
    void register_withDuplicateUsername_shouldThrowConflictException() {
        RegisterRequest request = new RegisterRequest("existing", "password123");
        when(userRepository.existsByUsername("existing")).thenReturn(true);

        ConflictException ex = assertThrows(ConflictException.class,
                () -> authService.register(request));
        assertEquals("Username already taken", ex.getMessage());
    }

    @Test
    void register_withExactly3CharUsername_shouldSucceed() {
        RegisterRequest request = new RegisterRequest("abc", "password123");
        when(userRepository.existsByUsername("abc")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("$2a$10$hash");
        User savedUser = new User("abc", "$2a$10$hash");
        savedUser.setId(2L);
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        RegisterResponse response = authService.register(request);

        assertEquals(2L, response.id());
        assertEquals("abc", response.username());
    }

    @Test
    void register_withExactly50CharUsername_shouldSucceed() {
        String username50 = "a".repeat(50);
        RegisterRequest request = new RegisterRequest(username50, "password123");
        when(userRepository.existsByUsername(username50)).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("$2a$10$hash");
        User savedUser = new User(username50, "$2a$10$hash");
        savedUser.setId(3L);
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        RegisterResponse response = authService.register(request);

        assertEquals(3L, response.id());
    }

    @Test
    void register_withExactly8CharPassword_shouldSucceed() {
        RegisterRequest request = new RegisterRequest("validuser", "12345678");
        when(userRepository.existsByUsername("validuser")).thenReturn(false);
        when(passwordEncoder.encode("12345678")).thenReturn("$2a$10$hash");
        User savedUser = new User("validuser", "$2a$10$hash");
        savedUser.setId(4L);
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        RegisterResponse response = authService.register(request);

        assertEquals(4L, response.id());
    }

    // --- Login tests ---

    @Test
    void login_withValidCredentials_shouldReturnToken() {
        LoginRequest request = new LoginRequest("testuser", "password123");
        User user = new User("testuser", "$2a$10$hashedpassword");
        user.setId(1L);
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "$2a$10$hashedpassword")).thenReturn(true);
        when(jwtUtil.generateToken(user)).thenReturn("jwt-token");
        when(jwtUtil.getExpirationMs()).thenReturn(3600000L);

        LoginResponse response = authService.login(request);

        assertEquals("jwt-token", response.token());
        assertEquals(3600000L, response.expiresIn());
    }

    @Test
    void login_withNonExistentUser_shouldThrowBadCredentials() {
        LoginRequest request = new LoginRequest("unknown", "password123");
        when(userRepository.findByUsername("unknown")).thenReturn(Optional.empty());

        BadCredentialsException ex = assertThrows(BadCredentialsException.class,
                () -> authService.login(request));
        assertEquals("Invalid credentials", ex.getMessage());
    }

    @Test
    void login_withWrongPassword_shouldThrowBadCredentials() {
        LoginRequest request = new LoginRequest("testuser", "wrongpassword");
        User user = new User("testuser", "$2a$10$hashedpassword");
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongpassword", "$2a$10$hashedpassword")).thenReturn(false);

        BadCredentialsException ex = assertThrows(BadCredentialsException.class,
                () -> authService.login(request));
        assertEquals("Invalid credentials", ex.getMessage());
    }
}
