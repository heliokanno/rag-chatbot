package com.example.ragchatbot.property;

import com.example.ragchatbot.application.dto.RegisterRequest;
import com.example.ragchatbot.application.dto.RegisterResponse;
import com.example.ragchatbot.domain.entity.User;
import com.example.ragchatbot.domain.exception.ValidationException;
import com.example.ragchatbot.infrastructure.persistence.UserRepository;
import com.example.ragchatbot.infrastructure.security.JwtUtil;
import com.example.ragchatbot.application.service.AuthService;
import net.jqwik.api.*;
import net.jqwik.api.constraints.IntRange;
import org.mockito.Mockito;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Property 11: Registration validation
 *
 * For any registration request, the Auth_Service accepts it if and only if the username
 * is between 3 and 50 characters AND the password is at least 8 characters. Requests
 * failing these constraints produce a 400 HTTP status code (ValidationException).
 *
 * **Validates: Requirements 5.8, 5.11**
 */
@Tag("full-platform-upgrade")
class RegistrationValidationPropertyTest {

    private final UserRepository userRepository = Mockito.mock(UserRepository.class);
    private final PasswordEncoder passwordEncoder = Mockito.mock(PasswordEncoder.class);
    private final JwtUtil jwtUtil = Mockito.mock(JwtUtil.class);
    private final AuthService authService = new AuthService(userRepository, passwordEncoder, jwtUtil);

    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void validRegistrationIsAccepted(
            @ForAll("validUsernames") String username,
            @ForAll("validPasswords") String password) {
        // Setup mocks for successful registration
        when(userRepository.existsByUsername(username)).thenReturn(false);
        when(passwordEncoder.encode(password)).thenReturn("$2a$10$encoded");
        User savedUser = new User(username, "$2a$10$encoded");
        savedUser.setId(1L);
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        RegisterRequest request = new RegisterRequest(username, password);
        RegisterResponse response = authService.register(request);

        assertNotNull(response);
        assertEquals(username, response.username());
        verify(userRepository).save(any(User.class));

        // Reset mocks for next iteration
        Mockito.reset(userRepository, passwordEncoder, jwtUtil);
    }

    @Property(tries = 100)
    @Tag("full-platform-upgrade")
    void invalidRegistrationIsRejectedWithValidationException(
            @ForAll("invalidRegistrations") RegisterRequest request) {
        // No mocking needed — validation should fail before repository is called
        ValidationException ex = assertThrows(ValidationException.class,
                () -> authService.register(request));

        assertNotNull(ex.getMessage());
        // Verify repository was never called (validation rejects early)
        verify(userRepository, never()).save(any(User.class));

        // Reset mocks for next iteration
        Mockito.reset(userRepository, passwordEncoder, jwtUtil);
    }

    // --- Generators ---

    @Provide
    Arbitrary<String> validUsernames() {
        return Arbitraries.strings()
                .ofMinLength(3)
                .ofMaxLength(50)
                .alpha()
                .ofMinLength(3); // ensure non-null printable chars
    }

    @Provide
    Arbitrary<String> validPasswords() {
        return Arbitraries.strings()
                .ofMinLength(8)
                .ofMaxLength(100)
                .alpha();
    }

    @Provide
    Arbitrary<RegisterRequest> invalidRegistrations() {
        Arbitrary<RegisterRequest> usernameTooShort = Arbitraries.strings()
                .ofMinLength(1)
                .ofMaxLength(2)
                .alpha()
                .flatMap(username -> Arbitraries.strings().ofMinLength(8).ofMaxLength(30).alpha()
                        .map(password -> new RegisterRequest(username, password)));

        Arbitrary<RegisterRequest> usernameTooLong = Arbitraries.strings()
                .ofMinLength(51)
                .ofMaxLength(80)
                .alpha()
                .flatMap(username -> Arbitraries.strings().ofMinLength(8).ofMaxLength(30).alpha()
                        .map(password -> new RegisterRequest(username, password)));

        Arbitrary<RegisterRequest> usernameNull = Arbitraries.strings()
                .ofMinLength(8)
                .ofMaxLength(30)
                .alpha()
                .map(password -> new RegisterRequest(null, password));

        Arbitrary<RegisterRequest> passwordTooShort = Arbitraries.strings()
                .ofMinLength(3)
                .ofMaxLength(50)
                .alpha()
                .flatMap(username -> Arbitraries.strings().ofMinLength(1).ofMaxLength(7).alpha()
                        .map(password -> new RegisterRequest(username, password)));

        Arbitrary<RegisterRequest> passwordNull = Arbitraries.strings()
                .ofMinLength(3)
                .ofMaxLength(50)
                .alpha()
                .map(username -> new RegisterRequest(username, null));

        return Arbitraries.oneOf(
                usernameTooShort,
                usernameTooLong,
                usernameNull,
                passwordTooShort,
                passwordNull
        );
    }
}
